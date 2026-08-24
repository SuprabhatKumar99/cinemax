// package com.cinemax.integration_tests.service;

// // import java.util.Date;
// // import java.util.UUID;

// // import javax.crypto.SecretKey;

// // import org.junit.jupiter.api.BeforeAll;
// // import org.springframework.test.context.DynamicPropertyRegistry;
// // import org.springframework.test.context.DynamicPropertySource;
// // import org.testcontainers.containers.GenericContainer;
// // import org.testcontainers.containers.KafkaContainer;
// // import org.testcontainers.containers.PostgreSQLContainer;
// // import org.testcontainers.elasticsearch.ElasticsearchContainer;
// // import org.testcontainers.junit.jupiter.Container;
// // import org.testcontainers.junit.jupiter.Testcontainers;
// // import org.testcontainers.utility.DockerImageName;

// // import io.jsonwebtoken.Jwts;
// // import io.jsonwebtoken.io.Decoders;
// // import io.jsonwebtoken.security.Keys;
// // import io.restassured.RestAssured;

// // /**
// //  * Base class for all integration tests.
// //  *
// //  * Starts real infrastructure in Docker via Testcontainers —
// //  * no mocks, no in-memory replacements.
// //  *
// //  * Containers are static (class-level) so they start once per JVM
// //  * and are shared across all test classes (Ryuk removes them on JVM exit).
// //  */
// // @Testcontainers
// // public abstract class BaseIntegrationTest {

// //     // ─── Test secret (same for all services in test scope) ───────────────────
// //     protected static final String TEST_JWT_SECRET =
// //         "dGVzdC1zZWNyZXQta2V5LWZvci1jaW5lbWF4LWludGVncmF0aW9uLXRlc3Rz"; // base64

// //     // ─── Shared containers ────────────────────────────────────────────────────

// //     @Container
// //     static final PostgreSQLContainer<?> postgres =
// //         new PostgreSQLContainer<>("postgres:16-alpine")
// //             .withDatabaseName("cinemax_test")
// //             .withUsername("postgres")
// //             .withPassword("postgres")
// //             .withReuse(true);   // reuse across test runs for faster CI

// //     @Container
// //     static final GenericContainer<?> redis =
// //         new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
// //             .withExposedPorts(6379)
// //             .withReuse(true);

// //     @Container
// //     static final KafkaContainer kafka =
// //         new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.6.1"))
// //             .withReuse(true);

// //     @Container
// //     static final ElasticsearchContainer elasticsearch =
// //         new ElasticsearchContainer(
// //             DockerImageName.parse("docker.elastic.co/elasticsearch/elasticsearch:8.13.0"))
// //             .withEnv("xpack.security.enabled", "false")
// //             .withEnv("discovery.type", "single-node")
// //             .withReuse(true);

// //     // ─── Wire container ports into Spring properties ──────────────────────────

// //     @DynamicPropertySource
// //     static void registerProperties(DynamicPropertyRegistry registry) {
// //         // PostgreSQL
// //         registry.add("spring.datasource.url",      postgres::getJdbcUrl);
// //         registry.add("spring.datasource.username",  postgres::getUsername);
// //         registry.add("spring.datasource.password",  postgres::getPassword);

// //         // Redis
// //         registry.add("spring.data.redis.host",
// //             () -> redis.getHost());
// //         registry.add("spring.data.redis.port",
// //             () -> redis.getMappedPort(6379));

// //         // Kafka
// //         registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);

// //         // Elasticsearch
// //         registry.add("spring.elasticsearch.uris",
// //             () -> "http://" + elasticsearch.getHttpHostAddress());

// //         // JWT
// //         registry.add("jwt.secret", () -> TEST_JWT_SECRET);
// //     }

// //     // ─── REST Assured base URI (set per subclass) ─────────────────────────────

// //     @BeforeAll
// //     static void configureRestAssured() {
// //         RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
// //     }

// //     // ─── Token factory ────────────────────────────────────────────────────────

// //     protected static String generateToken(UUID userId, String email, String role) {
// //         SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(TEST_JWT_SECRET));
// //         return Jwts.builder()
// //             .subject(userId.toString())
// //             .issuer("cinemax")
// //             .claim("email", email)
// //             .claim("role",  role)
// //             .claim("type",  "ACCESS")
// //             .id(UUID.randomUUID().toString())
// //             .issuedAt(new Date())
// //             .expiration(new Date(System.currentTimeMillis() + 900_000))
// //             .signWith(key)
// //             .compact();
// //     }

// //     protected static String customerToken(UUID userId) {
// //         return generateToken(userId, "test@cinemax.com", "CUSTOMER");
// //     }

// //     protected static String adminToken() {
// //         return generateToken(UUID.randomUUID(), "admin@cinemax.com", "ADMIN");
// //     }

// //     protected static String ownerToken(UUID ownerId) {
// //         return generateToken(ownerId, "owner@cinemax.com", "THEATER_OWNER");
// //     }
// // }

// import java.util.Date;
// import java.util.UUID;

// import javax.crypto.SecretKey;

// import org.junit.jupiter.api.BeforeAll;

// import io.jsonwebtoken.Jwts;
// import io.jsonwebtoken.io.Decoders;
// import io.jsonwebtoken.security.Keys;
// import io.restassured.RestAssured;

// public abstract class BaseIntegrationTest {

//     protected static final String GATEWAY_URL = "http://localhost:8080";
//     protected static final String AUTH_URL = "http://localhost:8081";
//     protected static final String MOVIE_URL = "http://localhost:8082";
//     protected static final String BOOKING_URL = "http://localhost:8083";

//     // ─── Test secret (same for all services in test scope) ───────────────────
//     protected static final String TEST_JWT_SECRET =
//         "dGVzdC1zZWNyZXQta2V5LWZvci1jaW5lbWF4LWludGVncmF0aW9uLXRlc3Rz"; // base64


//     @BeforeAll
//     static void configureRestAssured() {
//         RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
//     }

//     protected static String generateToken(
//             UUID userId,
//             String email,
//             String role) {

//         SecretKey key =
//             Keys.hmacShaKeyFor(
//                 Decoders.BASE64.decode(TEST_JWT_SECRET));

//         return Jwts.builder()
//             .subject(userId.toString())
//             .issuer("cinemax")
//             .claim("email", email)
//             .claim("role", role)
//             .claim("type", "ACCESS")
//             .id(UUID.randomUUID().toString())
//             .issuedAt(new Date())
//             .expiration(
//                 new Date(System.currentTimeMillis() + 900_000))
//             .signWith(key)
//             .compact();
//     }

//     protected static String customerToken(UUID userId) {
//         return generateToken(
//             userId,
//             "test@cinemax.com",
//             "CUSTOMER");
//     }

//     protected static String adminToken() {
//         return generateToken(
//             UUID.randomUUID(),
//             "admin@cinemax.com",
//             "ADMIN");
//     }

//     protected static String ownerToken(UUID ownerId) {
//         return generateToken(
//             ownerId,
//             "owner@cinemax.com",
//             "THEATER_OWNER");
//     }
// }

package com.cinemax.integration_tests.service;

import static io.restassured.RestAssured.given;

import org.junit.jupiter.api.BeforeAll;

import io.restassured.RestAssured;

public abstract class BaseIntegrationTest {

    protected static final String GATEWAY_URL =
            "http://localhost:8080";

    protected static final String AUTH_URL =
            "http://localhost:8081";

    protected static final String MOVIE_URL =
            "http://localhost:8082";

    protected static final String BOOKING_URL =
            "http://localhost:8083";

    /*
     * Test accounts must already exist in your local Auth database.
     *
     * Use the same credentials that work with:
     *
     * POST http://localhost:8081/api/v1/auth/login
     */

    protected static final String CUSTOMER_EMAIL =
            "alice@test.com";

    protected static final String CUSTOMER_PASSWORD =
            "Pass1234!";

    protected static final String ADMIN_EMAIL =
            "bogacruz@cinemax.com";

    protected static final String ADMIN_PASSWORD =
            "Pagli1234!";

    protected static final String OWNER_EMAIL =
            "owner@cinemax.com";

    protected static final String OWNER_PASSWORD =
            "YOUR_OWNER_PASSWORD";

    @BeforeAll
    static void configureRestAssured() {
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    /**
     * Login through the REAL Auth Service and return its access token.
     */
    protected static String login(
            String email,
            String password) {

        return given()
                .baseUri(AUTH_URL)
                .basePath("/api/v1/auth")
                .contentType("application/json")
                .body("""
                    {
                        "email": "%s",
                        "password": "%s"
                    }
                    """.formatted(email, password))
            .when()
                .post("/login")
            .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getString("accessToken");
    }

    /**
     * Real CUSTOMER token.
     */
    protected static String customerToken() {
        return login(
                CUSTOMER_EMAIL,
                CUSTOMER_PASSWORD
        );
    }

    /**
     * Real ADMIN token.
     */
    protected static String adminToken() {
        return login(
                ADMIN_EMAIL,
                ADMIN_PASSWORD
        );
    }

    /**
     * Real THEATER_OWNER token.
     */
    protected static String ownerToken() {
        return login(
                OWNER_EMAIL,
                OWNER_PASSWORD
        );
    }
}