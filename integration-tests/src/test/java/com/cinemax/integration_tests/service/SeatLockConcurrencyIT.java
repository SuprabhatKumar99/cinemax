// package com.cinemax.integration_tests.service;


// import io.restassured.RestAssured;
// import io.restassured.response.Response;
// import org.junit.jupiter.api.*;
// import org.springframework.boot.test.context.SpringBootTest;
// import org.springframework.boot.test.web.server.LocalServerPort;

// import java.util.ArrayList;
// import java.util.List;
// import java.util.UUID;
// import java.util.concurrent.*;
// import java.util.concurrent.atomic.AtomicInteger;

// import static io.restassured.RestAssured.given;
// import static org.assertj.core.api.Assertions.assertThat;

// /**
//  * Concurrency integration test — validates that the Redis Lua script
//  * prevents double-booking when N threads all try to lock the same seats.
//  *
//  * This is the most important correctness test in the entire suite.
//  * Expected result: exactly 1 thread succeeds, all others get 409.
//  */
// // @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
// class SeatLockConcurrencyIT extends BaseIntegrationTest {

//     // @LocalServerPort int port;

//     private static final UUID SHOW_ID = UUID.fromString("3ac2ea5c-9db8-47a3-a1a7-e4f1d83b9e20");

//     // @BeforeEach
//     // void setUp() {
//     //     RestAssured.port     = port;
//     //     RestAssured.basePath = "/api/v1/bookings";
//     // }
//     @BeforeEach
//     void setUp() {
//         RestAssured.baseURI = BOOKING_URL;
//         RestAssured.basePath = "/api/v1/bookings";
//     }

//     @Test
//     @DisplayName("50 concurrent threads → exactly 1 can lock [A1, A2], 49 get 409")
//     void concurrentSeatLock_onlyOneLockSucceeds() throws InterruptedException {
//         int threadCount = 50;
//         ExecutorService executor = Executors.newFixedThreadPool(threadCount);
//         CountDownLatch  startGate = new CountDownLatch(1);  // all threads wait to fire at once
//         CountDownLatch  doneLatch  = new CountDownLatch(threadCount);

//         AtomicInteger successes = new AtomicInteger(0);
//         AtomicInteger conflicts = new AtomicInteger(0);
//         AtomicInteger errors    = new AtomicInteger(0);

//         List<Future<Integer>> futures = new ArrayList<>();

//         for (int i = 0; i < threadCount; i++) {
//             final String token = customerToken();
//             futures.add(executor.submit(() -> {
//                 try {
//                     startGate.await();   // wait for all threads to be ready, then fire
//                     Response res = given()
//                         .header("Authorization", "Bearer " + token)
//                         .contentType("application/json")
//                         .body("""
//                             { "showId": "%s", "seatIds": ["A1", "A2"] }
//                             """.formatted(SHOW_ID))
//                     .when()
//                         .post("/lock");

//                     return res.getStatusCode();
//                 } catch (Exception e) {
//                     return -1;
//                 } finally {
//                     doneLatch.countDown();
//                 }
//             }));
//         }

//         startGate.countDown();   // fire all threads simultaneously
//         doneLatch.await(30, TimeUnit.SECONDS);
//         executor.shutdown();

//         for (Future<Integer> f : futures) {
//             try {
//                 int status = f.get();
//                 if (status == 200)      successes.incrementAndGet();
//                 else if (status == 409) conflicts.incrementAndGet();
//                 else                    errors.incrementAndGet();
//             } catch (ExecutionException ignored) {
//                 errors.incrementAndGet();
//             }
//         }

//         System.out.printf(
//             "Concurrency test results: successes=%d, conflicts=%d, errors=%d%n",
//             successes.get(), conflicts.get(), errors.get()
//         );

//         // CRITICAL assertion: exactly one thread must succeed
//         assertThat(successes.get())
//             .as("Exactly one seat lock must succeed — atomicity guarantee")
//             .isEqualTo(1);

//         assertThat(conflicts.get())
//             .as("All other threads must receive 409 Conflict")
//             .isEqualTo(threadCount - 1);

//         assertThat(errors.get())
//             .as("No unexpected errors")
//             .isZero();
//     }

//     @Test
//     @DisplayName("20 threads for different seat pairs — all should succeed (no contention)")
//     void concurrentLock_differentSeats_allSucceed() throws InterruptedException {
//         int threadCount = 20;
//         // Each thread locks a unique pair of seats
//         String[][] seatPairs = {
//             {"B1","B2"}, {"C1","C2"}, {"D1","D2"}, {"E1","E2"}, {"F1","F2"},
//             {"G1","G2"}, {"H1","H2"}, {"I1","I2"}, {"J1","J2"}, {"K1","K2"},
//             {"L1","L2"}, {"M1","M2"}, {"N1","N2"}, {"O1","O2"}, {"P1","P2"},
//             {"Q1","Q2"}, {"R1","R2"}, {"S1","S2"}, {"T1","T2"}, {"U1","U2"},
//         };

//         ExecutorService executor  = Executors.newFixedThreadPool(threadCount);
//         CountDownLatch  startGate = new CountDownLatch(1);
//         CountDownLatch  doneLatch  = new CountDownLatch(threadCount);
//         AtomicInteger   successes = new AtomicInteger(0);

//         for (int i = 0; i < threadCount; i++) {
//             final String token = customerToken();
//             final String[] seats = seatPairs[i];
//             executor.submit(() -> {
//                 try {
//                     startGate.await();
//                     Response res = given()
//                         .header("Authorization", "Bearer " + token)
//                         .contentType("application/json")
//                         .body("""
//                             { "showId": "%s", "seatIds": ["%s", "%s"] }
//                             """.formatted(SHOW_ID, seats[0], seats[1]))
//                     .when()
//                         .post("/lock");

//                     if (res.getStatusCode() == 200) successes.incrementAndGet();
//                 } catch (Exception ignored) {
//                 } finally {
//                     doneLatch.countDown();
//                 }
//             });
//         }

//         startGate.countDown();
//         doneLatch.await(30, TimeUnit.SECONDS);
//         executor.shutdown();

//         assertThat(successes.get())
//             .as("All %d threads with unique seats should succeed", threadCount)
//             .isEqualTo(threadCount);
//     }
// }

package com.cinemax.integration_tests.service;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.restassured.RestAssured;
import io.restassured.response.Response;

/**
 * Concurrency integration test — validates that the Redis Lua script
 * prevents double-booking when N threads all try to lock the same seats.
 *
 * This is the most important correctness test in the entire suite.
 *
 * Expected result:
 * - Same seats: exactly 1 succeeds, remaining threads get 409.
 * - Different seats: every thread succeeds.
 *
 * Runs against the locally running Booking Service.
 */
class SeatLockConcurrencyIT extends BaseIntegrationTest {

    /*
     * IMPORTANT:
     * Use an actual show ID from your local database.
     *
     * This show must contain all seats used by these tests:
     *
     * A1-A2
     * B1-B2
     * C1-C2
     * ...
     * T1-T2
     *
     * Do NOT use UUID.randomUUID() here.
     */
    private static final UUID SHOW_ID =
            UUID.fromString(
                "3ac2ea5c-9db8-47a3-a1a7-e4f1d83b9e20"
            );

    @BeforeEach
    void setUp() {
        RestAssured.baseURI = BOOKING_URL;
        RestAssured.basePath = "/api/v1/bookings";
    }

    @Test
    @DisplayName(
        "50 concurrent threads → exactly 1 can lock [A1, A2], 49 get 409"
    )
    void concurrentSeatLock_onlyOneLockSucceeds()
            throws InterruptedException {

        int threadCount = 50;

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        CountDownLatch startGate =
                new CountDownLatch(1);

        CountDownLatch doneLatch =
                new CountDownLatch(threadCount);

        AtomicInteger successes =
                new AtomicInteger(0);

        AtomicInteger conflicts =
                new AtomicInteger(0);

        AtomicInteger errors =
                new AtomicInteger(0);

        List<Future<Integer>> futures =
                new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {

            final String token = customerToken();

            futures.add(
                executor.submit(() -> {

                    try {
                        startGate.await();

                        Response res =
                                given()
                                    .header(
                                        "Authorization",
                                        "Bearer " + token
                                    )
                                    .contentType("application/json")
                                    .body("""
                                        {
                                            "showId": "%s",
                                            "seatIds": ["A1", "A2"]
                                        }
                                        """.formatted(SHOW_ID))
                                .when()
                                    .post("/lock");

                        return res.getStatusCode();

                    } catch (Exception e) {

                        return -1;

                    } finally {

                        doneLatch.countDown();
                    }
                })
            );
        }

        /*
         * Release all threads at approximately the same time.
         */
        startGate.countDown();

        boolean completed =
                doneLatch.await(
                    30,
                    TimeUnit.SECONDS
                );

        executor.shutdown();

        if (!completed) {
            executor.shutdownNow();

            throw new AssertionError(
                "Concurrency test did not finish within 30 seconds"
            );
        }

        for (Future<Integer> future : futures) {

            try {

                int status = future.get();

                if (status == 200) {

                    successes.incrementAndGet();

                } else if (status == 409) {

                    conflicts.incrementAndGet();

                } else {

                    errors.incrementAndGet();

                    System.out.println(
                        "Unexpected HTTP status: " + status
                    );
                }

            } catch (Exception e) {

                errors.incrementAndGet();

                e.printStackTrace();
            }
        }

        System.out.printf(
            "Concurrency test results: " +
            "successes=%d, conflicts=%d, errors=%d%n",
            successes.get(),
            conflicts.get(),
            errors.get()
        );

        assertThat(successes.get())
            .as(
                "Exactly one seat lock must succeed — " +
                "atomicity guarantee"
            )
            .isEqualTo(1);

        assertThat(conflicts.get())
            .as(
                "All other threads must receive 409 Conflict"
            )
            .isEqualTo(threadCount - 1);

        assertThat(errors.get())
            .as(
                "No unexpected errors"
            )
            .isZero();
    }

    @Test
    @DisplayName(
        "20 threads for different seat pairs — all should succeed"
    )
    void concurrentLock_differentSeats_allSucceed()
            throws InterruptedException {

        String[][] seatPairs = {
            {"B1", "B2"},
            {"C1", "C2"},
            {"D1", "D2"},
            {"E1", "E2"},
            {"F1", "F2"},
            {"G1", "G2"},
            {"H1", "H2"},
            {"I1", "I2"},
            {"J1", "J2"},
            {"K1", "K2"},
            {"L1", "L2"},
            {"M1", "M2"},
            {"N1", "N2"},
            {"O1", "O2"},
            {"P1", "P2"},
            {"Q1", "Q2"},
            {"R1", "R2"},
            {"S1", "S2"},
            {"T1", "T2"},
            {"U1", "U2"}
        };

        int threadCount = seatPairs.length;

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        CountDownLatch startGate =
                new CountDownLatch(1);

        CountDownLatch doneLatch =
                new CountDownLatch(threadCount);

        AtomicInteger successes =
                new AtomicInteger(0);

        AtomicInteger conflicts =
                new AtomicInteger(0);

        AtomicInteger errors =
                new AtomicInteger(0);

        List<Future<Integer>> futures =
                new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {

            final String token = customerToken();

            final String[] seats =
                    seatPairs[i];

            futures.add(
                executor.submit(() -> {

                    try {

                        startGate.await();

                        Response res =
                                given()
                                    .header(
                                        "Authorization",
                                        "Bearer " + token
                                    )
                                    .contentType("application/json")
                                    .body("""
                                        {
                                            "showId": "%s",
                                            "seatIds": ["%s", "%s"]
                                        }
                                        """.formatted(
                                            SHOW_ID,
                                            seats[0],
                                            seats[1]
                                        ))
                                .when()
                                    .post("/lock");

                        return res.getStatusCode();

                    } catch (Exception e) {

                        return -1;

                    } finally {

                        doneLatch.countDown();
                    }
                })
            );
        }

        startGate.countDown();

        boolean completed =
                doneLatch.await(
                    30,
                    TimeUnit.SECONDS
                );

        executor.shutdown();

        if (!completed) {
            executor.shutdownNow();

            throw new AssertionError(
                "Concurrency test did not finish within 30 seconds"
            );
        }

        for (Future<Integer> future : futures) {

            try {

                int status = future.get();

                if (status == 200) {

                    successes.incrementAndGet();

                } else if (status == 409) {

                    conflicts.incrementAndGet();

                } else {

                    errors.incrementAndGet();

                    System.out.println(
                        "Unexpected HTTP status: " + status
                    );
                }

            } catch (Exception e) {

                errors.incrementAndGet();

                e.printStackTrace();
            }
        }

        System.out.printf(
            "Different-seat concurrency results: " +
            "successes=%d, conflicts=%d, errors=%d%n",
            successes.get(),
            conflicts.get(),
            errors.get()
        );

        assertThat(successes.get())
            .as(
                "All %d threads with unique seats should succeed",
                threadCount
            )
            .isEqualTo(threadCount);

        assertThat(conflicts.get())
            .as(
                "No unique-seat requests should conflict"
            )
            .isZero();

        assertThat(errors.get())
            .as(
                "No unexpected errors"
            )
            .isZero();
    }
}