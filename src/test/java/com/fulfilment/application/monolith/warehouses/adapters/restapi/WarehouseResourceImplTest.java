package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.notNullValue;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
public class WarehouseResourceImplTest {

  private static final String PATH = "warehouse";

  @Test
  public void testCreateWarehouseReturns200AndIsListed() {
    given()
        .contentType(ContentType.JSON)
        .body(warehouseJson("MWH.CREATE-1", "AMSTERDAM-001", 20, 5))
        .when()
        .post(PATH)
        .then()
        .statusCode(200)
        .body(
            "id", notNullValue(),
            "businessUnitCode", is("MWH.CREATE-1"),
            "capacity", is(20),
            "stock", is(5));

    given().when().get(PATH).then().statusCode(200).body(containsString("MWH.CREATE-1"));
  }

  @Test
  public void testGetWarehouseById() {
    given()
        .when()
        .get(PATH + "/2")
        .then()
        .statusCode(200)
        .body("id", is("2"), "businessUnitCode", is("MWH.012"));
  }

  @Test
  public void testGetUnknownOrInvalidIdReturns404() {
    given().when().get(PATH + "/9999").then().statusCode(404);
    given()
        .when()
        .get(PATH + "/abc")
        .then()
        .statusCode(404)
        .body("error", is("Warehouse with id abc does not exist"));
  }

  @Test
  public void testArchiveWarehouse() {
    String id =
        given()
            .contentType(ContentType.JSON)
            .body(warehouseJson("MWH.ARCHIVE-1", "AMSTERDAM-001", 10, 1))
            .when()
            .post(PATH)
            .then()
            .statusCode(200)
            .extract()
            .path("id");

    given().when().delete(PATH + "/" + id).then().statusCode(204);

    given().when().get(PATH + "/" + id).then().statusCode(404);
    given().when().get(PATH).then().statusCode(200).body(not(containsString("MWH.ARCHIVE-1")));
    given().when().delete(PATH + "/" + id).then().statusCode(404);
  }

  @Test
  public void testReplaceWarehouse() {
    String oldId = createWarehouse("MWH.REPLACE-1", 10, 5);

    String newId =
        given()
            .contentType(ContentType.JSON)
            .body(warehouseJson("MWH.REPLACE-1", "AMSTERDAM-002", 15, 5))
            .when()
            .post(PATH + "/MWH.REPLACE-1/replacement")
            .then()
            .statusCode(200)
            .body("businessUnitCode", is("MWH.REPLACE-1"), "capacity", is(15), "stock", is(5))
            .extract()
            .path("id");

    given().when().get(PATH + "/" + oldId).then().statusCode(404);
    given().when().get(PATH + "/" + newId).then().statusCode(200).body("capacity", is(15));
  }

  @Test
  public void testReplaceUnknownWarehouseReturns404() {
    given()
        .contentType(ContentType.JSON)
        .body(warehouseJson("MWH.NOPE", "AMSTERDAM-001", 10, 1))
        .when()
        .post(PATH + "/MWH.NOPE/replacement")
        .then()
        .statusCode(404)
        .body("error", is("Warehouse with business unit code MWH.NOPE does not exist"));
  }

  @Test
  public void testReplaceWithStockMismatchReturns400() {
    createWarehouse("MWH.REPLACE-2", 10, 5);

    given()
        .contentType(ContentType.JSON)
        .body(warehouseJson("MWH.REPLACE-2", "AMSTERDAM-001", 10, 4))
        .when()
        .post(PATH + "/MWH.REPLACE-2/replacement")
        .then()
        .statusCode(400)
        .body("error", is("Stock 4 must match the stock 5 of the replaced warehouse"));
  }

  @Test
  public void testFailedReplacementRollsBackArchive() {
    String oldId = createWarehouse("MWH.REPLACE-3", 10, 5);

    given()
        .contentType(ContentType.JSON)
        .body(warehouseJson("MWH.REPLACE-3", "PARIS-001", 10, 5))
        .when()
        .post(PATH + "/MWH.REPLACE-3/replacement")
        .then()
        .statusCode(400)
        .body("error", is("Location PARIS-001 does not exist"));

    given().when().get(PATH + "/" + oldId).then().statusCode(200);
  }

  @Test
  public void testArchiveUnknownWarehouseReturns404() {
    given().when().delete(PATH + "/9999").then().statusCode(404);
  }

  @Test
  public void testCreateWithDuplicateBusinessUnitCodeReturns400() {
    given()
        .contentType(ContentType.JSON)
        .body(warehouseJson("MWH.001", "AMSTERDAM-001", 10, 1))
        .when()
        .post(PATH)
        .then()
        .statusCode(400)
        .body("error", is("Warehouse with business unit code MWH.001 already exists"));
  }

  @Test
  public void testCreateWithUnknownLocationReturns400() {
    given()
        .contentType(ContentType.JSON)
        .body(warehouseJson("MWH.CREATE-2", "PARIS-001", 10, 1))
        .when()
        .post(PATH)
        .then()
        .statusCode(400)
        .body("error", is("Location PARIS-001 does not exist"));
  }

  @Test
  public void testCreateWithoutBodyReturns400() {
    given()
        .contentType(ContentType.JSON)
        .when()
        .post(PATH)
        .then()
        .statusCode(400)
        .body("violations[0].message", is("must not be null"));
  }

  private String createWarehouse(String code, int capacity, int stock) {
    return given()
        .contentType(ContentType.JSON)
        .body(warehouseJson(code, "AMSTERDAM-002", capacity, stock))
        .when()
        .post(PATH)
        .then()
        .statusCode(200)
        .extract()
        .path("id");
  }

  private String warehouseJson(String code, String location, int capacity, int stock) {
    return String.format(
        "{\"businessUnitCode\": \"%s\", \"location\": \"%s\", \"capacity\": %d, \"stock\": %d}",
        code, location, capacity, stock);
  }
}
