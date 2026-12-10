package tests.api;

import framework.ApiClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.matchesPattern;

class AuthApiTest {

    @Test
    void loginReturnsUuidToken() {
        given().spec(ApiClient.spec())
                .body(Map.of("username", "standard_user", "password", "secret_pass"))
                .post("/api/login")
                .then().statusCode(200)
                .body("token", matchesPattern("[0-9a-f-]{36}"));
    }

    @ParameterizedTest(name = "{0}/{1} -> {2}")
    @CsvSource({
            "standard_user, nope,        401, Invalid username or password",
            "ghost,         secret_pass, 401, Invalid username or password",
            "locked_user,   secret_pass, 403, This account is locked",
    })
    void rejectedLogins(String user, String pass, int status, String error) {
        given().spec(ApiClient.spec())
                .body(Map.of("username", user, "password", pass))
                .post("/api/login")
                .then().statusCode(status).body("error", equalTo(error));
    }

    @ParameterizedTest(name = "malformed body: {0}")
    @CsvSource(delimiter = '|', value = {"{}", "not json", "{\"username\":\"standard_user\"}"})
    void malformedBodyIs400(String body) {
        given().spec(ApiClient.spec()).body(body).post("/api/login").then().statusCode(400);
    }

    @Test
    void wrongMethodIs405() {
        given().spec(ApiClient.spec()).get("/api/login").then().statusCode(405);
    }
}
