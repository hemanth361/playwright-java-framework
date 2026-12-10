package tests.api;

import framework.ApiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static framework.ApiClient.authed;
import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

class CartApiTest {
    private String token;

    @BeforeEach
    void login() {
        token = ApiClient.loginStandardUser();
    }

    @Test
    void cartRequiresToken() {
        given().spec(ApiClient.spec()).get("/api/cart").then().statusCode(401);
        authed("not-a-real-token").get("/api/cart").then().statusCode(401);
    }

    @Test
    void newCartIsEmpty() {
        authed(token).get("/api/cart").then().statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/cart.json"))
                .body("items", hasSize(0)).body("totalCents", equalTo(0));
    }

    @Test
    void addingSameProductAccumulatesAndTotals() {
        ApiClient.addToCart(token, 2, 2);
        authed(token).body(Map.of("productId", 2, "qty", 3)).post("/api/cart")
                .then().statusCode(201)
                .body(matchesJsonSchemaInClasspath("schemas/cart.json"))
                .body("items[0].qty", equalTo(5))
                .body("items[0].lineTotalCents", equalTo(5 * 2599))
                .body("totalCents", equalTo(5 * 2599));
    }

    @ParameterizedTest(name = "qty {0} rejected")
    @ValueSource(ints = {0, -1, 11})
    void invalidQuantityIs400(int qty) {
        authed(token).body(Map.of("productId", 1, "qty", qty)).post("/api/cart")
                .then().statusCode(400);
        authed(token).get("/api/cart").then().body("items", hasSize(0));
    }

    @Test
    void cumulativeQuantityAboveLimitIs400() {
        ApiClient.addToCart(token, 1, 10);
        authed(token).body(Map.of("productId", 1, "qty", 1)).post("/api/cart").then().statusCode(400);
        authed(token).get("/api/cart").then().body("items[0].qty", equalTo(10));
    }

    @Test
    void unknownProductIs404() {
        authed(token).body(Map.of("productId", 999, "qty", 1)).post("/api/cart").then().statusCode(404);
    }

    @Test
    void deleteLineAndClearCart() {
        ApiClient.addToCart(token, 1, 1);
        ApiClient.addToCart(token, 3, 1);
        authed(token).delete("/api/cart/1").then().statusCode(204);
        authed(token).get("/api/cart").then().body("items", hasSize(1)).body("totalCents", equalTo(12999));
        authed(token).delete("/api/cart").then().statusCode(204);
        authed(token).get("/api/cart").then().body("items", hasSize(0));
    }

    @Test
    void cartsAreIsolatedBetweenSessions() {
        String other = ApiClient.loginStandardUser();
        ApiClient.addToCart(token, 4, 1);
        authed(other).get("/api/cart").then().body("items", hasSize(0));
    }
}
