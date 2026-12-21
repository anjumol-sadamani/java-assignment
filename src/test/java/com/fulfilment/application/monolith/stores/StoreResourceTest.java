package com.fulfilment.application.monolith.stores;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.hasItem;
import static org.hamcrest.CoreMatchers.hasItems;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
public class StoreResourceTest {

  private static final String PATH = "store";

  @InjectMock LegacyStoreManagerGateway legacyStoreManagerGateway;

  @Test
  public void testCreateCallsLegacySystemAfterCommit() {
    createStore("STORE-CREATE", 7);

    verify(legacyStoreManagerGateway)
        .createStoreOnLegacySystem(argThat(s -> s.id != null && "STORE-CREATE".equals(s.name)));
  }

  @Test
  public void testCreateWithIdReturns422AndSkipsLegacySystem() {
    given()
        .contentType(ContentType.JSON)
        .body("{\"id\": 99, \"name\": \"STORE-WITH-ID\", \"quantityProductsInStock\": 3}")
        .when()
        .post(PATH)
        .then()
        .statusCode(422)
        .body("error", is("Id was invalidly set on request."));

    given().when().get(PATH).then().body("name", not(hasItem("STORE-WITH-ID")));
    verifyNoInteractions(legacyStoreManagerGateway);
  }

  @Test
  public void testCreateFailingOnCommitSkipsLegacySystem() {
    // name is unique and KALLAX already exists, so the insert fails when the transaction commits
    given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"KALLAX\", \"quantityProductsInStock\": 1}")
        .when()
        .post(PATH)
        .then()
        .statusCode(500);

    verify(legacyStoreManagerGateway, never()).createStoreOnLegacySystem(any());
  }

  @Test
  public void testUpdateSendsPersistedStoreToLegacySystem() {
    long id = createStore("STORE-UPDATE", 1);

    given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"STORE-UPDATED\", \"quantityProductsInStock\": 4}")
        .when()
        .put(PATH + "/" + id)
        .then()
        .statusCode(200)
        .body("name", is("STORE-UPDATED"));

    verify(legacyStoreManagerGateway)
        .updateStoreOnLegacySystem(
            argThat(s -> s.id == id && "STORE-UPDATED".equals(s.name)
                && s.quantityProductsInStock == 4));
  }

  @Test
  public void testUpdateUnknownStoreReturns404AndSkipsLegacySystem() {
    given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"NOPE\"}")
        .when()
        .put(PATH + "/9999")
        .then()
        .statusCode(404);

    verifyNoInteractions(legacyStoreManagerGateway);
  }

  @Test
  public void testPatchSendsPersistedStoreToLegacySystem() {
    long id = createStore("STORE-PATCH", 2);

    given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"STORE-PATCHED\", \"quantityProductsInStock\": 3}")
        .when()
        .patch(PATH + "/" + id)
        .then()
        .statusCode(200);

    verify(legacyStoreManagerGateway)
        .updateStoreOnLegacySystem(argThat(s -> s.id == id && "STORE-PATCHED".equals(s.name)));
  }

  @Test
  public void testPatchOnlyNameKeepsStock() {
    long id = createStore("STORE-PATCH-NAME", 5);

    given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"STORE-PATCH-NAME-2\"}")
        .when()
        .patch(PATH + "/" + id)
        .then()
        .statusCode(200)
        .body("name", is("STORE-PATCH-NAME-2"), "quantityProductsInStock", is(5));
  }

  @Test
  public void testPatchOnlyStockKeepsNameAndUpdatesZeroStock() {
    long id = createStore("STORE-PATCH-STOCK", 0);

    given()
        .contentType(ContentType.JSON)
        .body("{\"quantityProductsInStock\": 8}")
        .when()
        .patch(PATH + "/" + id)
        .then()
        .statusCode(200)
        .body("name", is("STORE-PATCH-STOCK"), "quantityProductsInStock", is(8));
  }

  @Test
  public void testPatchUnknownStoreReturns404AndSkipsLegacySystem() {
    given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"NOPE\"}")
        .when()
        .patch(PATH + "/9999")
        .then()
        .statusCode(404);

    verifyNoInteractions(legacyStoreManagerGateway);
  }

  @Test
  public void testListStores() {
    given()
        .when()
        .get(PATH)
        .then()
        .statusCode(200)
        .body("name", hasItems("BESTÅ", "KALLAX", "TONSTAD"));
  }

  @Test
  public void testGetStoreById() {
    given()
        .when()
        .get(PATH + "/2")
        .then()
        .statusCode(200)
        .body("name", is("KALLAX"));
  }

  @Test
  public void testGetUnknownStoreReturns404() {
    given()
        .when()
        .get(PATH + "/9999")
        .then()
        .statusCode(404)
        .body("error", is("Store with id of 9999 does not exist."));
  }

  @Test
  public void testDeleteStore() {
    long id = createStore("STORE-DELETE", 1);

    given().when().delete(PATH + "/" + id).then().statusCode(204);

    given().when().get(PATH + "/" + id).then().statusCode(404);
  }

  @Test
  public void testDeleteUnknownStoreReturns404() {
    given().when().delete(PATH + "/9999").then().statusCode(404);
  }

  private long createStore(String name, int stock) {
    return given()
        .contentType(ContentType.JSON)
        .body("{\"name\": \"" + name + "\", \"quantityProductsInStock\": " + stock + "}")
        .when()
        .post(PATH)
        .then()
        .statusCode(201)
        .extract()
        .jsonPath()
        .getLong("id");
  }
}
