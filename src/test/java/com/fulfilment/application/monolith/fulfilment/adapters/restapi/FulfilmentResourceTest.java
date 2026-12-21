package com.fulfilment.application.monolith.fulfilment.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.Matchers.hasItem;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
public class FulfilmentResourceTest {

  private static final String PATH = "fulfilment";

  @Test
  public void testAssignReturns201AndIsListed() {
    post(3, 3, "MWH.023")
        .then()
        .statusCode(201)
        .body(
            "id", notNullValue(),
            "storeId", is(3),
            "productId", is(3),
            "warehouseBusinessUnitCode", is("MWH.023"));

    given()
        .when()
        .get(PATH)
        .then()
        .statusCode(200)
        .body("warehouseBusinessUnitCode", hasItem("MWH.023"));
  }

  @Test
  public void testDuplicateReturns409() {
    post(2, 2, "MWH.012").then().statusCode(201);
    post(2, 2, "MWH.012").then().statusCode(409);
  }

  @Test
  public void testUnknownReferencesReturn404() {
    post(999, 1, "MWH.001").then().statusCode(404).body("error", is("Store with id 999 does not exist"));
    post(1, 999, "MWH.001").then().statusCode(404);
    post(1, 1, "MWH.UNKNOWN").then().statusCode(404);
  }

  @Test
  public void testMissingFieldsReturn400() {
    given()
        .contentType(ContentType.JSON)
        .body("{\"storeId\": 1}")
        .when()
        .post(PATH)
        .then()
        .statusCode(400);
  }

  @Test
  public void testEmptyBodyOrBlankWarehouseReturn400() {
    given().contentType(ContentType.JSON).when().post(PATH).then().statusCode(400);
    post(1, 1, " ").then().statusCode(400);
  }

  private io.restassured.response.Response post(long storeId, long productId, String warehouse) {
    return given()
        .contentType(ContentType.JSON)
        .body(
            String.format(
                "{\"storeId\": %d, \"productId\": %d, \"warehouseBusinessUnitCode\": \"%s\"}",
                storeId, productId, warehouse))
        .when()
        .post(PATH);
  }
}
