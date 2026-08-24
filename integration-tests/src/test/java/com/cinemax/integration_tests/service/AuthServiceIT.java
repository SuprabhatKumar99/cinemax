// package com.cinemax.integration_tests.service;

// import static io.restassured.RestAssured.given;
// import static io.restassured.RestAssured.when;
// import static org.hamcrest.Matchers.anyOf;
// import static org.hamcrest.Matchers.containsString;
// import static org.hamcrest.Matchers.equalTo;
// import static org.hamcrest.Matchers.notNullValue;

// import java.util.UUID;

// import org.junit.jupiter.api.BeforeEach;
// import org.junit.jupiter.api.DisplayName;
// import org.junit.jupiter.api.MethodOrderer;
// import org.junit.jupiter.api.Order;
// import org.junit.jupiter.api.Test;
// import org.junit.jupiter.api.TestMethodOrder;
// import org.springframework.boot.test.context.SpringBootTest;
// import org.springframework.boot.test.web.server.LocalServerPort;
// import org.springframework.http.HttpStatus;

// import io.restassured.RestAssured;

// /**
//  * End-to-end integration tests for Auth Service.
//  * Runs against a real PostgreSQL + Redis started by Testcontainers.
//  */
// // @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
// @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
// class AuthServiceIT extends BaseIntegrationTest {

//     // @LocalServerPort
//     // int port;

//     private static String accessToken;
//     private static String refreshToken;
//     private static final String EMAIL    = "it_" + UUID.randomUUID() + "@cinemax.com";
//     private static final String PASSWORD = "IntTest@1234";

//     // @BeforeEach
//     // void setUp() {
//     //     RestAssured.port = port;
//     //     RestAssured.basePath = "/api/v1/auth";
//     // }

//     @BeforeEach
//     void setUp() {
//         RestAssured.baseURI = AUTH_URL;
//         RestAssured.basePath = "/api/v1/auth";
//     }

//     // ------------------------------------------------------------------ //
//     //  Register
//     // ------------------------------------------------------------------ //

//     @Test @Order(1)
//     @DisplayName("POST /register → 201 with token pair")
//     void register_returnsTokens() {
//         var response = given()
//             .contentType("application/json")
//             .body("""
//                 { "email": "%s", "password": "%s",
//                   "name": "IT User", "phone": "9876543210" }
//                 """.formatted(EMAIL, PASSWORD))
//         .when()
//             .post("/register")
//         .then()
//             .statusCode(HttpStatus.CREATED.value())
//             .body("accessToken",       notNullValue())
//             .body("refreshToken",      notNullValue())
//             .body("user.email",        equalTo(EMAIL))
//             .body("user.role",         equalTo("CUSTOMER"))
//             .body("expiresIn",         equalTo(900))
//             .extract().response();

//         accessToken  = response.jsonPath().getString("accessToken");
//         refreshToken = response.jsonPath().getString("refreshToken");
//     }

//     @Test @Order(2)
//     @DisplayName("POST /register with duplicate email → 409")
//     void register_duplicateEmail_returns409() {
//         given()
//             .contentType("application/json")
//             .body("""
//                 { "email": "%s", "password": "Another@1234",
//                   "name": "Duplicate", "phone": "9999999999" }
//                 """.formatted(EMAIL))
//         .when()
//             .post("/register")
//         .then()
//             .statusCode(HttpStatus.CONFLICT.value())
//             .body("message", containsString("already in use"));
//     }

//     // ------------------------------------------------------------------ //
//     //  Login
//     // ------------------------------------------------------------------ //

//     @Test @Order(3)
//     @DisplayName("POST /login → 200 with valid credentials")
//     void login_validCredentials_returns200() {
//         var response = given()
//             .contentType("application/json")
//             .body("""
//                 { "email": "%s", "password": "%s" }
//                 """.formatted(EMAIL, PASSWORD))
//         .when()
//             .post("/login")
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .body("accessToken",  notNullValue())
//             .body("refreshToken", notNullValue())
//             .extract().response();

//         accessToken  = response.jsonPath().getString("accessToken");
//         refreshToken = response.jsonPath().getString("refreshToken");
//     }

//     @Test @Order(4)
//     @DisplayName("POST /login → 401 with wrong password")
//     void login_wrongPassword_returns401() {
//         given()
//             .contentType("application/json")
//             .body("""
//                 { "email": "%s", "password": "WrongPassword123" }
//                 """.formatted(EMAIL))
//         .when()
//             .post("/login")
//         .then()
//             .statusCode(HttpStatus.UNAUTHORIZED.value())
//             .body("message", equalTo("Invalid credentials"));
//     }

//     // ------------------------------------------------------------------ //
//     //  Protected endpoint
//     // ------------------------------------------------------------------ //

//     @Test @Order(5)
//     @DisplayName("GET /me → 200 with valid access token")
//     void getMe_validToken_returns200() {
//         given()
//             .header("Authorization", "Bearer " + accessToken)
//         .when()
//             .get("/me")
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .body("email", equalTo(EMAIL))
//             .body("role",  equalTo("CUSTOMER"));
//     }

//     @Test @Order(6)
//     @DisplayName("GET /me → 403 without token")
//     void getMe_noToken_returns403() {
//         when()
//             .get("/me")
//         .then()
//             .statusCode(anyOf(equalTo(401), equalTo(403)));
//     }

//     // ------------------------------------------------------------------ //
//     //  Token refresh
//     // ------------------------------------------------------------------ //

//     @Test @Order(7)
//     @DisplayName("POST /refresh → 200 with new token pair")
//     void refresh_validToken_returnsNewPair() {
//         given()
//             .contentType("application/json")
//             .body("""
//                 { "refreshToken": "%s" }
//                 """.formatted(refreshToken))
//         .when()
//             .post("/refresh")
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .body("accessToken",  notNullValue())
//             .body("refreshToken", notNullValue());
//     }

//     @Test @Order(8)
//     @DisplayName("POST /refresh with old token → 401 (rotation revokes old)")
//     void refresh_usedToken_returns401() {
//         // The token was already rotated in the previous test
//         given()
//             .contentType("application/json")
//             .body("""
//                 { "refreshToken": "%s" }
//                 """.formatted(refreshToken))
//         .when()
//             .post("/refresh")
//         .then()
//             .statusCode(HttpStatus.UNAUTHORIZED.value());
//     }

//     // ------------------------------------------------------------------ //
//     //  Logout
//     // ------------------------------------------------------------------ //

//     @Test @Order(9)
//     @DisplayName("POST /logout → 200 and subsequent /me returns 401")
//     void logout_revokesToken() {
//         // Get a fresh token first
//         var loginResp = given()
//             .contentType("application/json")
//             .body("""
//                 { "email": "%s", "password": "%s" }
//                 """.formatted(EMAIL, PASSWORD))
//         .when()
//             .post("/login")
//         .then()
//             .extract().response();

//         String freshToken = loginResp.jsonPath().getString("accessToken");
//         String freshRefresh = loginResp.jsonPath().getString("refreshToken");

//         // Logout
//         given()
//             .header("Authorization", "Bearer " + freshToken)
//             .contentType("application/json")
//             .body("""
//                 { "refreshToken": "%s" }
//                 """.formatted(freshRefresh))
//         .when()
//             .post("/logout")
//         .then()
//             .statusCode(HttpStatus.OK.value());

//         // Token should now be blacklisted in Redis
//         given()
//             .header("Authorization", "Bearer " + freshToken)
//         .when()
//             .get("/me")
//         .then()
//             .statusCode(anyOf(equalTo(401), equalTo(403)));
//     }

//     // ------------------------------------------------------------------ //
//     //  Validation
//     // ------------------------------------------------------------------ //

//     @Test @Order(10)
//     @DisplayName("POST /register with invalid email → 400")
//     void register_invalidEmail_returns400() {
//         given()
//             .contentType("application/json")
//             .body("""
//                 { "email": "not-an-email", "password": "Pass@1234",
//                   "name": "Test", "phone": "9876543210" }
//                 """)
//         .when()
//             .post("/register")
//         .then()
//             .statusCode(HttpStatus.BAD_REQUEST.value())
//             .body("email", notNullValue());   // validation error on email field
//     }

//     @Test @Order(11)
//     @DisplayName("POST /register with short password → 400")
//     void register_shortPassword_returns400() {
//         given()
//             .contentType("application/json")
//             .body("""
//                 { "email": "new@test.com", "password": "short",
//                   "name": "Test", "phone": "9876543210" }
//                 """)
//         .when()
//             .post("/register")
//         .then()
//             .statusCode(HttpStatus.BAD_REQUEST.value())
//             .body("password", notNullValue());
//     }
// }

package com.cinemax.integration_tests.service;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.http.HttpStatus;

import io.restassured.RestAssured;

/**
 * End-to-end integration tests for Auth Service.
 *
 * Runs against the locally running Auth Service.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AuthServiceIT extends BaseIntegrationTest {

    private static String accessToken;
    private static String refreshToken;

    private static final String EMAIL = "alice@test.com";
            // "it_" + UUID.randomUUID() + "@cinemax.com";

    private static final String PASSWORD = "Pass1234!";
            // "IntTest@1234";

    @BeforeEach
    void setUp() {
        RestAssured.baseURI = AUTH_URL;
        RestAssured.basePath = "/api/v1/auth";
    }

    // ------------------------------------------------------------------
    // Register
    // ------------------------------------------------------------------

    @Test
    @Order(1)
    @DisplayName("POST /register → 201 with token pair")
    void register_returnsTokens() {

        var response =
                given()
                    .contentType("application/json")
                    .body("""
                        {
                            "email": "%s",
                            "password": "%s",
                            "name": "IT User",
                            "phone": "9876543210"
                        }
                        """.formatted(EMAIL, PASSWORD))
                .when()
                    .post("/register")
                .then()
                    .statusCode(HttpStatus.CREATED.value())
                    .body("accessToken", notNullValue())
                    .body("refreshToken", notNullValue())
                    .body("user.email", equalTo(EMAIL))
                    .body("user.role", equalTo("CUSTOMER"))
                    .body("expiresIn", equalTo(900))
                    .extract()
                    .response();

        accessToken = response.jsonPath().getString("accessToken");
        refreshToken = response.jsonPath().getString("refreshToken");
    }

    @Test
    @Order(2)
    @DisplayName("POST /register with duplicate email → 409")
    void register_duplicateEmail_returns409() {

        given()
            .contentType("application/json")
            .body("""
                {
                    "email": "%s",
                    "password": "Another@1234",
                    "name": "Duplicate",
                    "phone": "9999999999"
                }
                """.formatted(EMAIL))
        .when()
            .post("/register")
        .then()
            .statusCode(HttpStatus.CONFLICT.value())
            .body("message", containsString("already in use"));
    }

    // ------------------------------------------------------------------
    // Login
    // ------------------------------------------------------------------

    @Test
    @Order(3)
    @DisplayName("POST /login → 200 with valid credentials")
    void login_validCredentials_returns200() {

        var response =
                given()
                    .contentType("application/json")
                    .body("""
                        {
                            "email": "%s",
                            "password": "%s"
                        }
                        """.formatted(EMAIL, PASSWORD))
                .when()
                    .post("/login")
                .then()
                    .statusCode(HttpStatus.OK.value())
                    .body("accessToken", notNullValue())
                    .body("refreshToken", notNullValue())
                    .extract()
                    .response();

        accessToken = response.jsonPath().getString("accessToken");
        refreshToken = response.jsonPath().getString("refreshToken");
    }

    @Test
    @Order(4)
    @DisplayName("POST /login → 401 with wrong password")
    void login_wrongPassword_returns401() {

        given()
            .contentType("application/json")
            .body("""
                {
                    "email": "%s",
                    "password": "WrongPassword123"
                }
                """.formatted(EMAIL))
        .when()
            .post("/login")
        .then()
            .statusCode(HttpStatus.UNAUTHORIZED.value())
            .body("message", equalTo("Invalid credentials"));
    }

    // ------------------------------------------------------------------
    // Protected endpoint
    // ------------------------------------------------------------------

    @Test
    @Order(5)
    @DisplayName("GET /me → 200 with valid access token")
    void getMe_validToken_returns200() {

        given()
            .header("Authorization", "Bearer " + accessToken)
        .when()
            .get("/me")
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("email", equalTo(EMAIL))
            .body("role", equalTo("CUSTOMER"));
    }

    @Test
    @Order(6)
    @DisplayName("GET /me → 401/403 without token")
    void getMe_noToken_returns403() {

        given()
        .when()
            .get("/me")
        .then()
            .statusCode(anyOf(
                equalTo(HttpStatus.UNAUTHORIZED.value()),
                equalTo(HttpStatus.FORBIDDEN.value())
            ));
    }

    // ------------------------------------------------------------------
    // Token refresh
    // ------------------------------------------------------------------

    @Test
    @Order(7)
    @DisplayName("POST /refresh → 200 with new token pair")
    void refresh_validToken_returnsNewPair() {

        var response =
                given()
                    .contentType("application/json")
                    .body("""
                        {
                            "refreshToken": "%s"
                        }
                        """.formatted(refreshToken))
                .when()
                    .post("/refresh")
                .then()
                    .statusCode(HttpStatus.OK.value())
                    .body("accessToken", notNullValue())
                    .body("refreshToken", notNullValue())
                    .extract()
                    .response();

        /*
         * Keep the old refreshToken intentionally.
         *
         * Test #8 verifies refresh-token rotation by attempting
         * to use the old token again.
         */
        String newAccessToken =
                response.jsonPath().getString("accessToken");

        String newRefreshToken =
                response.jsonPath().getString("refreshToken");

        // Sanity checks for rotation
        if (newAccessToken == null || newRefreshToken == null) {
            throw new AssertionError(
                    "Refresh endpoint did not return a new token pair");
        }
    }

    @Test
    @Order(8)
    @DisplayName("POST /refresh with old token → 401")
    void refresh_usedToken_returns401() {

        /*
         * The token was already rotated in the previous test.
         * Therefore the original refreshToken should now be invalid.
         */
        given()
            .contentType("application/json")
            .body("""
                {
                    "refreshToken": "%s"
                }
                """.formatted(refreshToken))
        .when()
            .post("/refresh")
        .then()
            .statusCode(HttpStatus.UNAUTHORIZED.value());
    }

    // ------------------------------------------------------------------
    // Logout
    // ------------------------------------------------------------------

    @Test
    @Order(9)
    @DisplayName("POST /logout → 200 and subsequent /me returns 401/403")
    void logout_revokesToken() {

        // Get a fresh token first
        var loginResp =
                given()
                    .contentType("application/json")
                    .body("""
                        {
                            "email": "%s",
                            "password": "%s"
                        }
                        """.formatted(EMAIL, PASSWORD))
                .when()
                    .post("/login")
                .then()
                    .statusCode(HttpStatus.OK.value())
                    .extract()
                    .response();

        String freshToken =
                loginResp.jsonPath().getString("accessToken");

        String freshRefresh =
                loginResp.jsonPath().getString("refreshToken");

        // Make sure login returned tokens before continuing
        if (freshToken == null || freshRefresh == null) {
            throw new AssertionError(
                    "Login did not return a valid token pair");
        }

        // Logout
        given()
            .header("Authorization", "Bearer " + freshToken)
            .contentType("application/json")
            .body("""
                {
                    "refreshToken": "%s"
                }
                """.formatted(freshRefresh))
        .when()
            .post("/logout")
        .then()
            .statusCode(HttpStatus.OK.value());

        // Token should now be blacklisted in Redis
        given()
            .header("Authorization", "Bearer " + freshToken)
        .when()
            .get("/me")
        .then()
            .statusCode(anyOf(
                equalTo(HttpStatus.UNAUTHORIZED.value()),
                equalTo(HttpStatus.FORBIDDEN.value())
            ));
    }

    // ------------------------------------------------------------------
    // Validation
    // ------------------------------------------------------------------

    @Test
    @Order(10)
    @DisplayName("POST /register with invalid email → 400")
    void register_invalidEmail_returns400() {

        given()
            .contentType("application/json")
            .body("""
                {
                    "email": "not-an-email",
                    "password": "Pass@1234",
                    "name": "Test",
                    "phone": "9876543210"
                }
                """)
        .when()
            .post("/register")
        .then()
            .statusCode(HttpStatus.BAD_REQUEST.value())
            .body("email", notNullValue());
    }

    @Test
    @Order(11)
    @DisplayName("POST /register with short password → 400")
    void register_shortPassword_returns400() {

        given()
            .contentType("application/json")
            .body("""
                {
                    "email": "new@test.com",
                    "password": "short",
                    "name": "Test",
                    "phone": "9876543210"
                }
                """)
        .when()
            .post("/register")
        .then()
            .statusCode(HttpStatus.BAD_REQUEST.value())
            .body("password", notNullValue());
    }
}