// package com.cinemax.integration_tests.service;

// import static io.restassured.RestAssured.given;
// import static org.hamcrest.Matchers.containsString;
// import static org.hamcrest.Matchers.containsStringIgnoringCase;
// import static org.hamcrest.Matchers.empty;
// import static org.hamcrest.Matchers.equalTo;
// import static org.hamcrest.Matchers.everyItem;
// import static org.hamcrest.Matchers.greaterThanOrEqualTo;
// import static org.hamcrest.Matchers.hasItem;
// import static org.hamcrest.Matchers.hasItems;
// import static org.hamcrest.Matchers.lessThanOrEqualTo;
// import static org.hamcrest.Matchers.not;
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
//  * Integration tests for Movie Service — movie CRUD,
//  * Elasticsearch search, autocomplete, and show scheduling.
//  */
// // @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
// @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
// class MovieServiceIT extends BaseIntegrationTest {

//     // @LocalServerPort int port;

//     private static final String ADMIN_TOKEN = adminToken();
//     private static final String OWNER_TOKEN = ownerToken(UUID.randomUUID());
//     private static final String USER_TOKEN  = customerToken(UUID.randomUUID());

//     private static String movieId;
//     private static String theaterId;
//     private static String screenId;

//     // @BeforeEach
//     // void setUp() {
//     //     RestAssured.port     = port;
//     //     RestAssured.basePath = "/api/v1";
//     // }

//     @BeforeEach
//     void setUp() {
//         RestAssured.baseURI = MOVIE_URL;
//         RestAssured.basePath = "/api/v1/movies";
//     }
//     // ------------------------------------------------------------------ //
//     //  Movie CRUD
//     // ------------------------------------------------------------------ //

//     @Test @Order(1)
//     @DisplayName("POST /movies → 201 creates movie (Admin)")
//     void createMovie_admin_returns201() {
//         var response = given()
//             .header("Authorization", "Bearer " + ADMIN_TOKEN)
//             .contentType("application/json")
//             .body("""
//                 {
//                   "title":           "Inception IT",
//                   "description":     "A mind-bending thriller",
//                   "durationMinutes": 148,
//                   "releaseDate":     "2010-07-16",
//                   "language":        "English",
//                   "certificate":     "UA",
//                   "genres":          ["Sci-Fi", "Thriller"],
//                   "castMembers":     ["Leonardo DiCaprio", "Joseph Gordon-Levitt"],
//                   "languages":       ["English", "Hindi"],
//                   "imdbRating":      8.8,
//                   "status":          "NOW_SHOWING"
//                 }
//                 """)
//         .when()
//             .post("/movies")
//         .then()
//             .statusCode(HttpStatus.CREATED.value())
//             .body("id",              notNullValue())
//             .body("title",           equalTo("Inception IT"))
//             .body("status",          equalTo("NOW_SHOWING"))
//             .body("genres",          hasItems("Sci-Fi", "Thriller"))
//             .extract().response();

//         movieId = response.jsonPath().getString("id");
//     }

//     @Test @Order(2)
//     @DisplayName("POST /movies → 403 for CUSTOMER role")
//     void createMovie_customer_returns403() {
//         given()
//             .header("Authorization", "Bearer " + USER_TOKEN)
//             .contentType("application/json")
//             .body("""
//                 { "title": "Forbidden Movie", "durationMinutes": 100,
//                   "releaseDate": "2025-01-01", "language": "Hindi",
//                   "genres": ["Action"], "status": "NOW_SHOWING" }
//                 """)
//         .when()
//             .post("/movies")
//         .then()
//             .statusCode(HttpStatus.FORBIDDEN.value());
//     }

//     @Test @Order(3)
//     @DisplayName("GET /movies/{id} → 200 returns cached movie")
//     void getMovie_returns200() {
//         given()
//         .when()
//             .get("/movies/{id}", movieId)
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .body("id",    equalTo(movieId))
//             .body("title", equalTo("Inception IT"));

//         // Second call — should hit Redis cache (no functional difference, but tests it doesn't break)
//         given()
//         .when()
//             .get("/movies/{id}", movieId)
//         .then()
//             .statusCode(HttpStatus.OK.value());
//     }

//     @Test @Order(4)
//     @DisplayName("GET /movies/{id} → 404 for unknown ID")
//     void getMovie_unknownId_returns404() {
//         given()
//         .when()
//             .get("/movies/{id}", UUID.randomUUID())
//         .then()
//             .statusCode(HttpStatus.NOT_FOUND.value());
//     }

//     @Test @Order(5)
//     @DisplayName("PUT /movies/{id} → 200 updates movie status (Admin)")
//     void updateMovie_admin_returns200() {
//         given()
//             .header("Authorization", "Bearer " + ADMIN_TOKEN)
//             .contentType("application/json")
//             .body("""
//                 { "status": "NOW_SHOWING", "imdbRating": 9.0 }
//                 """)
//         .when()
//             .put("/movies/{id}", movieId)
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .body("imdbRating", equalTo(9.0f));
//     }

//     @Test @Order(6)
//     @DisplayName("GET /movies → 200 paginated list with status filter")
//     void listMovies_withStatusFilter() {
//         given()
//             .queryParam("status", "NOW_SHOWING")
//             .queryParam("page",   0)
//             .queryParam("size",   10)
//         .when()
//             .get("/movies")
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .body("content",   not(empty()))
//             .body("totalElements", greaterThanOrEqualTo(1))
//             .body("content.status", everyItem(equalTo("NOW_SHOWING")));
//     }

//     // ------------------------------------------------------------------ //
//     //  Elasticsearch Search
//     // ------------------------------------------------------------------ //

//     @Test @Order(7)
//     @DisplayName("GET /movies/search?q=inception → returns matching movies")
//     void search_fullText_returnsResults() throws InterruptedException {
//         // Small wait for ES indexing (async)
//         Thread.sleep(1500);

//         given()
//             .queryParam("q",          "inception")
//             .queryParam("nowShowing", true)
//         .when()
//             .get("/movies/search")
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .body("$",          not(empty()))
//             .body("[0].title",  containsStringIgnoringCase("inception"));
//     }

//     @Test @Order(8)
//     @DisplayName("GET /movies/search/autocomplete?q=inc → returns suggestions")
//     void autocomplete_returnsResults() throws InterruptedException {
//         Thread.sleep(500);

//         given()
//             .queryParam("q",    "inc")
//             .queryParam("size", 5)
//         .when()
//             .get("/movies/search/autocomplete")
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .body("$",       not(empty()))
//             .body("[0]",     containsStringIgnoringCase("inc"))
//             .body("size()",  lessThanOrEqualTo(5));
//     }

//     @Test @Order(9)
//     @DisplayName("GET /movies/search/filter?genre=Sci-Fi → filtered results")
//     void filter_byGenre_returnsFiltered() {
//         given()
//             .queryParam("genre",  "Sci-Fi")
//             .queryParam("status", "NOW_SHOWING")
//         .when()
//             .get("/movies/search/filter")
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .body("$",              not(empty()))
//             .body("[0].genres",     hasItem("Sci-Fi"));
//     }

//     // ------------------------------------------------------------------ //
//     //  Theater & Screen
//     // ------------------------------------------------------------------ //

//     @Test @Order(10)
//     @DisplayName("POST /theaters → 201 creates theater (Theater Owner)")
//     void createTheater_owner_returns201() {
//         var response = given()
//             .header("Authorization", "Bearer " + OWNER_TOKEN)
//             .contentType("application/json")
//             .body("""
//                 {
//                   "name":     "PVR IT Cinema",
//                   "city":     "Mumbai",
//                   "locality": "Juhu",
//                   "address":  "Juhu Tara Road, Mumbai"
//                 }
//                 """)
//         .when()
//             .post("/theaters")
//         .then()
//             .statusCode(HttpStatus.CREATED.value())
//             .body("id",   notNullValue())
//             .body("name", equalTo("PVR IT Cinema"))
//             .body("city", equalTo("Mumbai"))
//             .extract().response();

//         theaterId = response.jsonPath().getString("id");
//     }

//     @Test @Order(11)
//     @DisplayName("GET /theaters/city/{city} → returns theaters in city")
//     void getTheatersByCity_returnsResults() {
//         given()
//         .when()
//             .get("/theaters/city/Mumbai")
//         .then()
//             .statusCode(HttpStatus.OK.value())
//             .body("$",         not(empty()))
//             .body("[0].city",  equalTo("Mumbai"));
//     }

//     @Test @Order(12)
//     @DisplayName("POST /theaters/{id}/screens → 201 adds screen with layout")
//     void addScreen_returns201() {
//         var response = given()
//             .header("Authorization", "Bearer " + OWNER_TOKEN)
//             .contentType("application/json")
//             .body("""
//                 {
//                   "name":       "Screen 1",
//                   "type":       "STANDARD",
//                   "totalSeats": 100,
//                   "layout": {
//                     "rows": [
//                       { "label": "A", "seats": [
//                           { "number": 1, "type": "REGULAR", "x": 0, "y": 0 },
//                           { "number": 2, "type": "REGULAR", "x": 1, "y": 0 }
//                         ]
//                       }
//                     ]
//                   }
//                 }
//                 """)
//         .when()
//             .post("/theaters/{theaterId}/screens", theaterId)
//         .then()
//             .statusCode(HttpStatus.CREATED.value())
//             .body("id",         notNullValue())
//             .body("name",       equalTo("Screen 1"))
//             .body("totalSeats", equalTo(100))
//             .extract().response();

//         screenId = response.jsonPath().getString("id");
//     }

//     // ------------------------------------------------------------------ //
//     //  Show Scheduling
//     // ------------------------------------------------------------------ //

//     @Test @Order(13)
//     @DisplayName("POST /shows → 201 schedules a show")
//     void createShow_returns201() {
//         given()
//             .header("Authorization", "Bearer " + OWNER_TOKEN)
//             .contentType("application/json")
//             .body("""
//                 {
//                   "movieId":   "%s",
//                   "screenId":  "%s",
//                   "startTime": "2025-12-01T14:00:00",
//                   "language":  "English",
//                   "pricing": {
//                     "REGULAR": 200.00,
//                     "PREMIUM": 300.00,
//                     "VIP":     500.00
//                   }
//                 }
//                 """.formatted(movieId, screenId))
//         .when()
//             .post("/shows")
//         .then()
//             .statusCode(HttpStatus.CREATED.value())
//             .body("movieTitle",     equalTo("Inception IT"))
//             .body("availableSeats", equalTo(100))
//             .body("status",         equalTo("SCHEDULED"))
//             .body("pricing.REGULAR", equalTo(200.0f));
//     }

//     @Test @Order(14)
//     @DisplayName("POST /shows with overlapping time → 409 conflict")
//     void createShow_overlap_returns409() {
//         given()
//             .header("Authorization", "Bearer " + OWNER_TOKEN)
//             .contentType("application/json")
//             .body("""
//                 {
//                   "movieId":   "%s",
//                   "screenId":  "%s",
//                   "startTime": "2025-12-01T14:30:00",
//                   "language":  "Hindi",
//                   "pricing": { "REGULAR": 150.00 }
//                 }
//                 """.formatted(movieId, screenId))
//         .when()
//             .post("/shows")
//         .then()
//             .statusCode(HttpStatus.CONFLICT.value())
//             .body("message", containsString("already booked"));
//     }

//     @Test @Order(15)
//     @DisplayName("DELETE /movies/{id} → 204 deletes movie and removes from ES")
//     void deleteMovie_returns204() {
//         given()
//             .header("Authorization", "Bearer " + ADMIN_TOKEN)
//         .when()
//             .delete("/movies/{id}", movieId)
//         .then()
//             .statusCode(HttpStatus.NO_CONTENT.value());

//         // Confirm gone from DB
//         given()
//         .when()
//             .get("/movies/{id}", movieId)
//         .then()
//             .statusCode(HttpStatus.NOT_FOUND.value());
//     }
// }

package com.cinemax.integration_tests.service;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.not;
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
 * Integration tests for Movie Service — movie CRUD,
 * Elasticsearch search, autocomplete, and show scheduling.
 *
 * Runs against the locally running Movie Service.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MovieServiceIT extends BaseIntegrationTest {

    private static final String ADMIN_TOKEN = adminToken();
    private static final String OWNER_TOKEN = ownerToken();
    private static final String USER_TOKEN = customerToken();

    private static String movieId;
    private static String theaterId;
    private static String screenId;

    @BeforeEach
    void setUp() {
        RestAssured.baseURI = MOVIE_URL;
        RestAssured.basePath = "/api/v1";
    }

    // ------------------------------------------------------------------
    // Movie CRUD
    // ------------------------------------------------------------------

    @Test
    @Order(1)
    @DisplayName("POST /movies → 201 creates movie (Admin)")
    void createMovie_admin_returns201() {

        var response =
                given()
                    .header("Authorization", "Bearer " + ADMIN_TOKEN)
                    .contentType("application/json")
                    .body("""
                        {
                          "title": "Inception IT",
                          "description": "A mind-bending thriller",
                          "durationMinutes": 148,
                          "releaseDate": "2010-07-16",
                          "language": "English",
                          "certificate": "UA",
                          "genres": ["Sci-Fi", "Thriller"],
                          "castMembers": [
                              "Leonardo DiCaprio",
                              "Joseph Gordon-Levitt"
                          ],
                          "languages": ["English", "Hindi"],
                          "imdbRating": 8.8,
                          "status": "NOW_SHOWING"
                        }
                        """)
                .when()
                    .post("/movies")
                .then()
                    .statusCode(HttpStatus.CREATED.value())
                    .body("id", notNullValue())
                    .body("title", equalTo("Inception IT"))
                    .body("status", equalTo("NOW_SHOWING"))
                    .body("genres", hasItems("Sci-Fi", "Thriller"))
                    .extract()
                    .response();

        movieId = response.jsonPath().getString("id");
    }

    @Test
    @Order(2)
    @DisplayName("POST /movies → 403 for CUSTOMER role")
    void createMovie_customer_returns403() {

        given()
            .header("Authorization", "Bearer " + USER_TOKEN)
            .contentType("application/json")
            .body("""
                {
                  "title": "Forbidden Movie",
                  "durationMinutes": 100,
                  "releaseDate": "2025-01-01",
                  "language": "Hindi",
                  "genres": ["Action"],
                  "status": "NOW_SHOWING"
                }
                """)
        .when()
            .post("/movies")
        .then()
            .statusCode(HttpStatus.FORBIDDEN.value());
    }

    @Test
    @Order(3)
    @DisplayName("GET /movies/{id} → 200 returns cached movie")
    void getMovie_returns200() {

        given()
        .when()
            .get("/movies/{id}", movieId)
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("id", equalTo(movieId))
            .body("title", equalTo("Inception IT"));

        // Second call should hit Redis cache
        given()
        .when()
            .get("/movies/{id}", movieId)
        .then()
            .statusCode(HttpStatus.OK.value());
    }

    @Test
    @Order(4)
    @DisplayName("GET /movies/{id} → 404 for unknown ID")
    void getMovie_unknownId_returns404() {

        given()
        .when()
            .get("/movies/{id}", UUID.randomUUID())
        .then()
            .statusCode(HttpStatus.NOT_FOUND.value());
    }

    @Test
    @Order(5)
    @DisplayName("PUT /movies/{id} → 200 updates movie status (Admin)")
    void updateMovie_admin_returns200() {

        given()
            .header("Authorization", "Bearer " + ADMIN_TOKEN)
            .contentType("application/json")
            .body("""
                {
                  "status": "NOW_SHOWING",
                  "imdbRating": 9.0
                }
                """)
        .when()
            .put("/movies/{id}", movieId)
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("imdbRating", equalTo(9.0f));
    }

    @Test
    @Order(6)
    @DisplayName("GET /movies → 200 paginated list with status filter")
    void listMovies_withStatusFilter() {

        given()
            .queryParam("status", "NOW_SHOWING")
            .queryParam("page", 0)
            .queryParam("size", 10)
        .when()
            .get("/movies")
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("content", not(empty()))
            .body("totalElements", greaterThanOrEqualTo(1))
            .body("content.status", everyItem(equalTo("NOW_SHOWING")));
    }

    // ------------------------------------------------------------------
    // Elasticsearch Search
    // ------------------------------------------------------------------

    @Test
    @Order(7)
    @DisplayName("GET /movies/search?q=inception → returns matching movies")
    void search_fullText_returnsResults() throws InterruptedException {

        // Give Elasticsearch time to index asynchronously
        Thread.sleep(1500);

        given()
            .queryParam("q", "inception")
            .queryParam("nowShowing", true)
        .when()
            .get("/movies/search")
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("$", not(empty()))
            .body("[0].title",
                    containsStringIgnoringCase("inception"));
    }

    @Test
    @Order(8)
    @DisplayName("GET /movies/search/autocomplete?q=inc → returns suggestions")
    void autocomplete_returnsResults() throws InterruptedException {

        Thread.sleep(500);

        given()
            .queryParam("q", "inc")
            .queryParam("size", 5)
        .when()
            .get("/movies/search/autocomplete")
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("$", not(empty()))
            .body("[0]",
                    containsStringIgnoringCase("inc"))
            .body("size()", lessThanOrEqualTo(5));
    }

    @Test
    @Order(9)
    @DisplayName("GET /movies/search/filter?genre=Sci-Fi → filtered results")
    void filter_byGenre_returnsFiltered() {

        given()
            .queryParam("genre", "Sci-Fi")
            .queryParam("status", "NOW_SHOWING")
        .when()
            .get("/movies/search/filter")
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("$", not(empty()))
            .body("[0].genres", hasItem("Sci-Fi"));
    }

    // ------------------------------------------------------------------
    // Theater & Screen
    // ------------------------------------------------------------------

    @Test
    @Order(10)
    @DisplayName("POST /theaters → 201 creates theater (Theater Owner)")
    void createTheater_owner_returns201() {

        var response =
                given()
                    .header("Authorization", "Bearer " + OWNER_TOKEN)
                    .contentType("application/json")
                    .body("""
                        {
                          "name": "PVR IT Cinema",
                          "city": "Mumbai",
                          "locality": "Juhu",
                          "address": "Juhu Tara Road, Mumbai"
                        }
                        """)
                .when()
                    .post("/theaters")
                .then()
                    .statusCode(HttpStatus.CREATED.value())
                    .body("id", notNullValue())
                    .body("name", equalTo("PVR IT Cinema"))
                    .body("city", equalTo("Mumbai"))
                    .extract()
                    .response();

        theaterId = response.jsonPath().getString("id");
    }

    @Test
    @Order(11)
    @DisplayName("GET /theaters/city/{city} → returns theaters in city")
    void getTheatersByCity_returnsResults() {

        given()
        .when()
            .get("/theaters/city/Mumbai")
        .then()
            .statusCode(HttpStatus.OK.value())
            .body("$", not(empty()))
            .body("[0].city", equalTo("Mumbai"));
    }

    @Test
    @Order(12)
    @DisplayName("POST /theaters/{id}/screens → 201 adds screen with layout")
    void addScreen_returns201() {

        var response =
                given()
                    .header("Authorization", "Bearer " + OWNER_TOKEN)
                    .contentType("application/json")
                    .body("""
                        {
                          "name": "Screen 1",
                          "type": "STANDARD",
                          "totalSeats": 100,
                          "layout": {
                            "rows": [
                              {
                                "label": "A",
                                "seats": [
                                  {
                                    "number": 1,
                                    "type": "REGULAR",
                                    "x": 0,
                                    "y": 0
                                  },
                                  {
                                    "number": 2,
                                    "type": "REGULAR",
                                    "x": 1,
                                    "y": 0
                                  }
                                ]
                              }
                            ]
                          }
                        }
                        """)
                .when()
                    .post("/theaters/{theaterId}/screens", theaterId)
                .then()
                    .statusCode(HttpStatus.CREATED.value())
                    .body("id", notNullValue())
                    .body("name", equalTo("Screen 1"))
                    .body("totalSeats", equalTo(100))
                    .extract()
                    .response();

        screenId = response.jsonPath().getString("id");
    }

    // ------------------------------------------------------------------
    // Show Scheduling
    // ------------------------------------------------------------------

    @Test
    @Order(13)
    @DisplayName("POST /shows → 201 schedules a show")
    void createShow_returns201() {

        given()
            .header("Authorization", "Bearer " + OWNER_TOKEN)
            .contentType("application/json")
            .body("""
                {
                  "movieId": "%s",
                  "screenId": "%s",
                  "startTime": "2026-12-01T14:00:00",
                  "language": "English",
                  "pricing": {
                    "REGULAR": 200.00,
                    "PREMIUM": 300.00,
                    "VIP": 500.00
                  }
                }
                """.formatted(movieId, screenId))
        .when()
            .post("/shows")
        .then()
            .statusCode(HttpStatus.CREATED.value())
            .body("movieTitle", equalTo("Inception IT"))
            .body("availableSeats", equalTo(100))
            .body("status", equalTo("SCHEDULED"))
            .body("pricing.REGULAR", equalTo(200.0f));
    }

    @Test
    @Order(14)
    @DisplayName("POST /shows with overlapping time → 409 conflict")
    void createShow_overlap_returns409() {

        given()
            .header("Authorization", "Bearer " + OWNER_TOKEN)
            .contentType("application/json")
            .body("""
                {
                  "movieId": "%s",
                  "screenId": "%s",
                  "startTime": "2026-12-01T14:30:00",
                  "language": "Hindi",
                  "pricing": {
                    "REGULAR": 150.00
                  }
                }
                """.formatted(movieId, screenId))
        .when()
            .post("/shows")
        .then()
            .statusCode(HttpStatus.CONFLICT.value())
            .body("message", containsString("already booked"));
    }

    // ------------------------------------------------------------------
    // Delete
    // ------------------------------------------------------------------

    @Test
    @Order(15)
    @DisplayName("DELETE /movies/{id} → 204 deletes movie and removes from ES")
    void deleteMovie_returns204() {

        given()
            .header("Authorization", "Bearer " + ADMIN_TOKEN)
        .when()
            .delete("/movies/{id}", movieId)
        .then()
            .statusCode(HttpStatus.NO_CONTENT.value());

        // Confirm gone from DB
        given()
        .when()
            .get("/movies/{id}", movieId)
        .then()
            .statusCode(HttpStatus.NOT_FOUND.value());
    }
}