// package com.cinemax.integration_tests.service;

// import static io.restassured.RestAssured.given;
// import static org.hamcrest.Matchers.containsString;
// import static org.hamcrest.Matchers.empty;
// import static org.hamcrest.Matchers.equalTo;
// import static org.hamcrest.Matchers.everyItem;
// import static org.hamcrest.Matchers.greaterThan;
// import static org.hamcrest.Matchers.greaterThanOrEqualTo;
// import static org.hamcrest.Matchers.hasItems;
// import static org.hamcrest.Matchers.hasSize;
// import static org.hamcrest.Matchers.matchesPattern;
// import static org.hamcrest.Matchers.not;
// import static org.hamcrest.Matchers.notNullValue;
// import static org.junit.Assert.assertThat;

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
//  * Integration tests for Booking Service — seat locking, booking creation,
//  * payment initiation, and cancellation flows.
//  * Uses real PostgreSQL + Redis via Testcontainers.
//  */
// // @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
// @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
// class BookingServiceIT extends BaseIntegrationTest {

//     // @LocalServerPort int port;

//     private static final UUID   USER_ID  = UUID.randomUUID();
//     private static final UUID   SHOW_ID  = UUID.randomUUID();   // pre-seeded via SQL in @BeforeAll
//     private static final String TOKEN    = customerToken(USER_ID);

//     private static String lockToken;
//     private static String bookingId;
//     private static String bookingRef;

//     // @BeforeEach
//     // void setUp() {
//     //     RestAssured.port    = port;
//     //     RestAssured.basePath = "/api/v1";
//     // }

//     @BeforeEach
//     void setUp() {
//         RestAssured.baseURI = BOOKING_URL;
//         RestAssured.basePath = "/api/v1/bookings";
//     }

//     // ------------------------------------------------------------------ //
//     //  Seat Availability
//     // ------------------------------------------------------------------ //

//     @Test @Order(1)
//     @DisplayName("GET /bookings/shows/{showId}/seats → 200 all seats AVAILABLE")
//     void seatAvailability_allAvailable() {
//         given()
//             .header("Authorization", "Bearer " + TOKEN)
//         .when()
//             .get("/bookings/shows/{showId}/seats", SHOW_ID)
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .body("showId",  equalTo(SHOW_ID.toString()))
//             .body("seats",   not(empty()))
//             .body("seats.state", everyItem(equalTo("AVAILABLE")));
//     }

//     // ------------------------------------------------------------------ //
//     //  Seat Locking
//     // ------------------------------------------------------------------ //

//     @Test @Order(2)
//     @DisplayName("POST /bookings/lock → 200 returns lockToken and pricing")
//     void lockSeats_success() {
//         var response = given()
//             .header("Authorization", "Bearer " + TOKEN)
//             .contentType("application/json")
//             .body("""
//                 { "showId": "%s", "seatIds": ["A1", "A2"] }
//                 """.formatted(SHOW_ID))
//         .when()
//             .post("/bookings/lock")
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .body("success",          equalTo(true))
//             .body("lockToken",        notNullValue())
//             .body("expiresInSeconds", equalTo(300))
//             .body("lockedSeats",      hasItems("A1", "A2"))
//             .body("pricing",          not(empty()))
//             .extract().response();

//         lockToken = response.jsonPath().getString("lockToken");
//         assertThat(lockToken, notNullValue());
//     }

//     @Test @Order(3)
//     @DisplayName("POST /bookings/lock same seats → 409 conflict (seats already locked)")
//     void lockSeats_conflict_returns409() {
//         // A second user tries to lock the same seats — must be rejected
//         String anotherToken = customerToken(UUID.randomUUID());

//         given()
//             .header("Authorization", "Bearer " + anotherToken)
//             .contentType("application/json")
//             .body("""
//                 { "showId": "%s", "seatIds": ["A1", "A2"] }
//                 """.formatted(SHOW_ID))
//         .when()
//             .post("/bookings/lock")
//         .then()
//             .statusCode(HttpStatus.CONFLICT.value())
//             .body("message", containsString("no longer available"));
//     }

//     @Test @Order(4)
//     @DisplayName("GET /bookings/shows/{showId}/seats → A1, A2 now LOCKED")
//     void seatAvailability_lockedSeatsVisible() {
//         given()
//             .header("Authorization", "Bearer " + TOKEN)
//         .when()
//             .get("/bookings/shows/{showId}/seats", SHOW_ID)
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .body("seats.find { it.seatId == 'A1' }.state", equalTo("LOCKED"))
//             .body("seats.find { it.seatId == 'A2' }.state", equalTo("LOCKED"));
//     }

//     // ------------------------------------------------------------------ //
//     //  Booking Creation
//     // ------------------------------------------------------------------ //

//     @Test @Order(5)
//     @DisplayName("POST /bookings → 201 with valid lockToken")
//     void createBooking_success() {
//         var response = given()
//             .header("Authorization", "Bearer " + TOKEN)
//             .contentType("application/json")
//             .body("""
//                 { "showId": "%s", "seatIds": ["A1", "A2"], "lockToken": "%s" }
//                 """.formatted(SHOW_ID, lockToken))
//         .when()
//             .post("/bookings")
//         .then()
//             .statusCode(HttpStatus.CREATED.value())
//             .body("bookingRef",    matchesPattern("CX-[A-Z0-9]{6}"))
//             .body("status",        equalTo("PENDING"))
//             .body("seats",         hasSize(2))
//             .body("totalAmount",   greaterThan(0f))
//             .body("expiresAt",     notNullValue())
//             .extract().response();

//         bookingId  = response.jsonPath().getString("id");
//         bookingRef = response.jsonPath().getString("bookingRef");
//     }

//     @Test @Order(6)
//     @DisplayName("POST /bookings with same lockToken again → 409 duplicate booking")
//     void createBooking_duplicate_returns409() {
//         given()
//             .header("Authorization", "Bearer " + TOKEN)
//             .contentType("application/json")
//             .body("""
//                 { "showId": "%s", "seatIds": ["A1", "A2"], "lockToken": "%s" }
//                 """.formatted(SHOW_ID, lockToken))
//         .when()
//             .post("/bookings")
//         .then()
//             .statusCode(HttpStatus.CONFLICT.value())
//             .body("message", containsString("active booking"));
//     }

//     @Test @Order(7)
//     @DisplayName("POST /bookings with expired/invalid lockToken → 400")
//     void createBooking_invalidToken_returns400() {
//         String anotherToken = customerToken(UUID.randomUUID());

//         given()
//             .header("Authorization", "Bearer " + anotherToken)
//             .contentType("application/json")
//             .body("""
//                 { "showId": "%s", "seatIds": ["B1", "B2"], "lockToken": "INVALID000000000" }
//                 """.formatted(SHOW_ID))
//         .when()
//             .post("/bookings")
//         .then()
//             .statusCode(HttpStatus.BAD_REQUEST.value())
//             .body("message", containsString("expired or invalid"));
//     }

//     // ------------------------------------------------------------------ //
//     //  Booking History
//     // ------------------------------------------------------------------ //

//     @Test @Order(8)
//     @DisplayName("GET /bookings → 200 contains the created booking")
//     void getBookingHistory_containsBooking() {
//         given()
//             .header("Authorization", "Bearer " + TOKEN)
//         .when()
//             .get("/bookings?page=0&size=10")
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .body("content",       not(empty()))
//             .body("content[0].bookingRef", equalTo(bookingRef))
//             .body("totalElements", greaterThanOrEqualTo(1));
//     }

//     @Test @Order(9)
//     @DisplayName("GET /bookings/{ref} → 200 returns correct booking")
//     void getBookingByRef_success() {
//         given()
//             .header("Authorization", "Bearer " + TOKEN)
//         .when()
//             .get("/bookings/{ref}", bookingRef)
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .body("bookingRef",  equalTo(bookingRef))
//             .body("status",      equalTo("PENDING"))
//             .body("showSnapshot.movieTitle", notNullValue());
//     }

//     @Test @Order(10)
//     @DisplayName("GET /bookings/{ref} with different user → 404 (access denied)")
//     void getBookingByRef_wrongUser_returns404() {
//         String anotherToken = customerToken(UUID.randomUUID());

//         given()
//             .header("Authorization", "Bearer " + anotherToken)
//         .when()
//             .get("/bookings/{ref}", bookingRef)
//         .then()
//             .statusCode(HttpStatus.NOT_FOUND.value());
//     }

//     // ------------------------------------------------------------------ //
//     //  Payment Initiation
//     // ------------------------------------------------------------------ //

//     @Test @Order(11)
//     @DisplayName("POST /payments/initiate → 200 returns Razorpay order details")
//     void initiatePayment_success() {
//         given()
//             .header("Authorization", "Bearer " + TOKEN)
//             .contentType("application/json")
//             .body("""
//                 { "bookingId": "%s" }
//                 """.formatted(bookingId))
//         .when()
//             .post("/payments/initiate")
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .body("gatewayOrderId", notNullValue())
//             .body("currency",       equalTo("INR"))
//             .body("amount",         greaterThan(0f))
//             .body("bookingRef",     equalTo(bookingRef))
//             .body("keyId",          notNullValue());
//     }

//     // ------------------------------------------------------------------ //
//     //  Cancellation
//     // ------------------------------------------------------------------ //

//     @Test @Order(12)
//     @DisplayName("DELETE /bookings/{id} → 204 cancels PENDING booking and releases seats")
//     void cancelBooking_success() {
//         // First lock + create a fresh booking to cancel
//         var lockResp = given()
//             .header("Authorization", "Bearer " + customerToken(UUID.randomUUID()))
//             .contentType("application/json")
//             .body("""
//                 { "showId": "%s", "seatIds": ["C1", "C2"] }
//                 """.formatted(SHOW_ID))
//         .when()
//             .post("/bookings/lock")
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .extract().response();

//         String token2     = customerToken(UUID.randomUUID());
//         String lockToken2 = lockResp.jsonPath().getString("lockToken");

//         var bookingResp = given()
//             .header("Authorization", "Bearer " + token2)
//             .contentType("application/json")
//             .body("""
//                 { "showId": "%s", "seatIds": ["C1", "C2"], "lockToken": "%s" }
//                 """.formatted(SHOW_ID, lockToken2))
//         .when()
//             .post("/bookings")
//         .then()
//             .statusCode(HttpStatus.CREATED.value())
//             .extract().response();

//         String newBookingId = bookingResp.jsonPath().getString("id");

//         // Cancel
//         given()
//             .header("Authorization", "Bearer " + token2)
//         .when()
//             .delete("/bookings/{id}", newBookingId)
//         .then()
//             .statusCode(HttpStatus.NO_CONTENT.value());

//         // Seats should be available again
//         given()
//             .header("Authorization", "Bearer " + TOKEN)
//         .when()
//             .get("/bookings/shows/{showId}/seats", SHOW_ID)
//         .then()
//             .body("seats.find { it.seatId == 'C1' }.state", equalTo("AVAILABLE"));
//     }
// }

package com.cinemax.integration_tests.service;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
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
import static org.hamcrest.Matchers.not;

/**
 * Integration tests for Booking Service — seat locking, booking creation,
 * payment initiation, and cancellation flows.
 *
 * Runs against the locally running Booking Service.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BookingServiceIT extends BaseIntegrationTest {

    private static final UUID USER_ID = UUID.randomUUID();

    /*
     * IMPORTANT:
     * This show must already exist in your local database and must have
     * seats A1, A2, B1, B2, C1 and C2.
     */
    private static final UUID SHOW_ID = UUID.fromString(
        "3ac2ea5c-9db8-47a3-a1a7-e4f1d83b9e20"
    );

    // private static final String TOKEN = customerToken(USER_ID);
    private static final String TOKEN = customerToken();

    private static String lockToken;
    private static String bookingId;
    private static String bookingRef;

    @BeforeEach
    void setUp() {
        RestAssured.baseURI = BOOKING_URL;
        RestAssured.basePath = "/api/v1";
    }

    // ------------------------------------------------------------------
    // Seat Availability
    // ------------------------------------------------------------------

    @Test
    @Order(1)
    @DisplayName("GET /bookings/shows/{showId}/seats → 200 all seats AVAILABLE")
    void seatAvailability_allAvailable() {

        given()
            .header("Authorization", "Bearer " + TOKEN)
        .when()
            .get("/bookings/shows/{showId}/seats", SHOW_ID)
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("showId", equalTo(SHOW_ID.toString()))
            .body("seats", not(empty()))
            .body("seats.state", everyItem(equalTo("AVAILABLE")));
    }

    // ------------------------------------------------------------------
    // Seat Locking
    // ------------------------------------------------------------------

    @Test
    @Order(2)
    @DisplayName("POST /bookings/lock → 200 returns lockToken and pricing")
    void lockSeats_success() {

        var response =
            given()
                .header("Authorization", "Bearer " + TOKEN)
                .contentType("application/json")
                .body("""
                    {
                        "showId": "%s",
                        "seatIds": ["A1", "A2"]
                    }
                    """.formatted(SHOW_ID))
            .when()
                .post("/bookings/lock")
            .then()
                .statusCode(HttpStatus.OK.value())
                .body("success", equalTo(true))
                .body("lockToken", notNullValue())
                .body("expiresInSeconds", equalTo(300))
                .body("lockedSeats", hasItems("A1", "A2"))
                .body("pricing", not(empty()))
                .extract()
                .response();

        lockToken = response.jsonPath().getString("lockToken");
    }

    @Test
    @Order(3)
    @DisplayName("POST /bookings/lock same seats → 409 conflict")
    void lockSeats_conflict_returns409() {

        String anotherToken =
            customerToken();

        given()
            .header("Authorization", "Bearer " + anotherToken)
            .contentType("application/json")
            .body("""
                {
                    "showId": "%s",
                    "seatIds": ["A1", "A2"]
                }
                """.formatted(SHOW_ID))
        .when()
            .post("/bookings/lock")
        .then()
            .statusCode(HttpStatus.CONFLICT.value())
            .body("message", containsString("no longer available"));
    }

    @Test
    @Order(4)
    @DisplayName("GET /bookings/shows/{showId}/seats → A1, A2 LOCKED")
    void seatAvailability_lockedSeatsVisible() {

        given()
            .header("Authorization", "Bearer " + TOKEN)
        .when()
            .get("/bookings/shows/{showId}/seats", SHOW_ID)
        .then()
            .statusCode(HttpStatus.OK.value())
            .body(
                "seats.find { it.seatId == 'A1' }.state",
                equalTo("LOCKED")
            )
            .body(
                "seats.find { it.seatId == 'A2' }.state",
                equalTo("LOCKED")
            );
    }

    // ------------------------------------------------------------------
    // Booking Creation
    // ------------------------------------------------------------------

    @Test
    @Order(5)
    @DisplayName("POST /bookings → 201 with valid lockToken")
    void createBooking_success() {

        var response =
            given()
                .header("Authorization", "Bearer " + TOKEN)
                .contentType("application/json")
                .body("""
                    {
                        "showId": "%s",
                        "seatIds": ["A1", "A2"],
                        "lockToken": "%s"
                    }
                    """.formatted(SHOW_ID, lockToken))
            .when()
                .post("/bookings")
            .then()
                .statusCode(HttpStatus.CREATED.value())
                .body(
                    "bookingRef",
                    matchesPattern("CX-[A-Z0-9]{6}")
                )
                .body("status", equalTo("PENDING"))
                .body("seats", hasSize(2))
                .body("totalAmount", greaterThan(0f))
                .body("expiresAt", notNullValue())
                .extract()
                .response();

        bookingId =
            response.jsonPath().getString("id");

        bookingRef =
            response.jsonPath().getString("bookingRef");
    }

    @Test
    @Order(6)
    @DisplayName("POST /bookings with same lockToken → 409 duplicate booking")
    void createBooking_duplicate_returns409() {

        given()
            .header("Authorization", "Bearer " + TOKEN)
            .contentType("application/json")
            .body("""
                {
                    "showId": "%s",
                    "seatIds": ["A1", "A2"],
                    "lockToken": "%s"
                }
                """.formatted(SHOW_ID, lockToken))
        .when()
            .post("/bookings")
        .then()
            .statusCode(HttpStatus.CONFLICT.value())
            .body("message", containsString("active booking"));
    }

    @Test
    @Order(7)
    @DisplayName("POST /bookings with invalid lockToken → 400")
    void createBooking_invalidToken_returns400() {

        String anotherToken =
            customerToken();

        given()
            .header("Authorization", "Bearer " + anotherToken)
            .contentType("application/json")
            .body("""
                {
                    "showId": "%s",
                    "seatIds": ["B1", "B2"],
                    "lockToken": "INVALID000000000"
                }
                """.formatted(SHOW_ID))
        .when()
            .post("/bookings")
        .then()
            .statusCode(HttpStatus.BAD_REQUEST.value())
            .body("message", containsString("expired or invalid"));
    }

    // ------------------------------------------------------------------
    // Booking History
    // ------------------------------------------------------------------

    @Test
    @Order(8)
    @DisplayName("GET /bookings → 200 contains created booking")
    void getBookingHistory_containsBooking() {

        given()
            .header("Authorization", "Bearer " + TOKEN)
        .when()
            .get("/bookings?page=0&size=10")
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("content", not(empty()))
            .body(
                "content[0].bookingRef",
                equalTo(bookingRef)
            )
            .body(
                "totalElements",
                greaterThanOrEqualTo(1)
            );
    }

    @Test
    @Order(9)
    @DisplayName("GET /bookings/{ref} → 200 returns correct booking")
    void getBookingByRef_success() {

        given()
            .header("Authorization", "Bearer " + TOKEN)
        .when()
            .get("/bookings/{ref}", bookingRef)
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("bookingRef", equalTo(bookingRef))
            .body("status", equalTo("PENDING"))
            .body(
                "showSnapshot.movieTitle",
                notNullValue()
            );
    }

    @Test
    @Order(10)
    @DisplayName("GET /bookings/{ref} different user → 404")
    void getBookingByRef_wrongUser_returns404() {

        String anotherToken =
            customerToken();

        given()
            .header("Authorization", "Bearer " + anotherToken)
        .when()
            .get("/bookings/{ref}", bookingRef)
        .then()
            .statusCode(HttpStatus.NOT_FOUND.value());
    }

    // ------------------------------------------------------------------
    // Payment
    // ------------------------------------------------------------------

    @Test
    @Order(11)
    @DisplayName("POST /payments/initiate → 200 returns payment order")
    void initiatePayment_success() {

        given()
            .header("Authorization", "Bearer " + TOKEN)
            .contentType("application/json")
            .body("""
                {
                    "bookingId": "%s"
                }
                """.formatted(bookingId))
        .when()
            .post("/payments/initiate")
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("gatewayOrderId", notNullValue())
            .body("currency", equalTo("INR"))
            .body("amount", greaterThan(0f))
            .body("bookingRef", equalTo(bookingRef))
            .body("keyId", notNullValue());
    }

    // ------------------------------------------------------------------
    // Cancellation
    // ------------------------------------------------------------------

    @Test
    @Order(12)
    @DisplayName("DELETE /bookings/{id} → 204 cancels PENDING booking")
    void cancelBooking_success() {

        /*
         * Use a DIFFERENT user for the fresh booking.
         */
        String token2 =
            customerToken();

        var lockResp =
            given()
                .header("Authorization", "Bearer " + token2)
                .contentType("application/json")
                .body("""
                    {
                        "showId": "%s",
                        "seatIds": ["C1", "C2"]
                    }
                    """.formatted(SHOW_ID))
            .when()
                .post("/bookings/lock")
            .then()
                .statusCode(HttpStatus.OK.value())
                .extract()
                .response();

        String lockToken2 =
            lockResp.jsonPath().getString("lockToken");

        var bookingResp =
            given()
                .header("Authorization", "Bearer " + token2)
                .contentType("application/json")
                .body("""
                    {
                        "showId": "%s",
                        "seatIds": ["C1", "C2"],
                        "lockToken": "%s"
                    }
                    """.formatted(SHOW_ID, lockToken2))
            .when()
                .post("/bookings")
            .then()
                .statusCode(HttpStatus.CREATED.value())
                .extract()
                .response();

        String newBookingId =
            bookingResp.jsonPath().getString("id");

        given()
            .header("Authorization", "Bearer " + token2)
        .when()
            .delete("/bookings/{id}", newBookingId)
        .then()
            .statusCode(HttpStatus.NO_CONTENT.value());

        // C1 and C2 should be available again
        given()
            .header("Authorization", "Bearer " + TOKEN)
        .when()
            .get("/bookings/shows/{showId}/seats", SHOW_ID)
        .then()
            .statusCode(HttpStatus.OK.value())
            .body(
                "seats.find { it.seatId == 'C1' }.state",
                equalTo("AVAILABLE")
            )
            .body(
                "seats.find { it.seatId == 'C2' }.state",
                equalTo("AVAILABLE")
            );
    }
}