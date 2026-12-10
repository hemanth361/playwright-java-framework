package framework;

import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

import java.util.Map;

import static io.restassured.RestAssured.given;

/** REST Assured request specs and helpers shared by API tests and UI test setup. */
public final class ApiClient {
    private ApiClient() {}

    public static RequestSpecification spec() {
        return new RequestSpecBuilder()
                .setBaseUri(TestApp.baseUrl())
                .setContentType(ContentType.JSON)
                .log(LogDetail.URI)
                .build();
    }

    public static RequestSpecification authed(String token) {
        return given().spec(spec()).header("Authorization", "Bearer " + token);
    }

    public static String login(String user, String password) {
        return given().spec(spec())
                .body(Map.of("username", user, "password", password))
                .post("/api/login")
                .then().statusCode(200)
                .extract().path("token");
    }

    public static String loginStandardUser() {
        return login("standard_user", "secret_pass");
    }

    public static void addToCart(String token, int productId, int qty) {
        authed(token).body(Map.of("productId", productId, "qty", qty))
                .post("/api/cart").then().statusCode(201);
    }
}
