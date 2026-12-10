package tests.api;

import framework.ApiClient;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

class ProductsApiTest {

    @Test
    void productsMatchContractSchema() {
        given().spec(ApiClient.spec()).get("/api/products")
                .then().statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/products.json"));
    }

    @Test
    void productIdsAreUniqueAndPricesPositive() {
        List<Integer> ids = given().spec(ApiClient.spec()).get("/api/products").path("id");
        List<Integer> prices = given().spec(ApiClient.spec()).get("/api/products").path("priceCents");
        assertThat(ids).hasSize(4).doesNotHaveDuplicates();
        assertThat(prices).allMatch(p -> p > 0);
    }
}
