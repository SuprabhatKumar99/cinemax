package com.cinemax.booking_service.service;

import com.cinemax.booking_service.exception.SeatLockException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SeatLockServiceTest {

    @Mock StringRedisTemplate redis;
    @Mock ValueOperations<String, String> valueOps;

    @InjectMocks SeatLockService seatLockService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(seatLockService, "seatLockTtlSeconds", 300L);
    }

    // ------------------------------------------------------------------ //
    //  lockSeats()
    // ------------------------------------------------------------------ //

    @Test
    @DisplayName("lockSeats: returns token when Lua script returns 1 (all seats free)")
    void lockSeats_allFree_returnsToken() {
        UUID showId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        List<String> seats = List.of("A1", "A2");

        when(redis.execute(any(RedisScript.class), anyList(), any(String[].class)))
            .thenReturn(1L);

        String token = seatLockService.lockSeats(showId, userId, seats);

        assertThat(token).isNotBlank();
        assertThat(token).hasSize(16);
        verify(redis).execute(any(RedisScript.class), anyList(), any(String[].class));
    }

    @Test
    @DisplayName("lockSeats: throws SeatLockException when Lua script returns 0 (conflict)")
    void lockSeats_conflict_throws() {
        UUID showId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        List<String> seats = List.of("A1", "A2");

        when(redis.execute(any(RedisScript.class), anyList(), any(String[].class)))
            .thenReturn(0L);

        assertThatThrownBy(() -> seatLockService.lockSeats(showId, userId, seats))
            .isInstanceOf(SeatLockException.class)
            .hasMessageContaining("no longer available");
    }

    @Test
    @DisplayName("lockSeats: throws IllegalArgumentException for empty seat list")
    void lockSeats_emptyList_throws() {
        assertThatThrownBy(() ->
            seatLockService.lockSeats(UUID.randomUUID(), UUID.randomUUID(), List.of()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("At least one seat");
    }

    @Test
    @DisplayName("lockSeats: throws IllegalArgumentException for duplicate seat IDs")
    void lockSeats_duplicateSeats_throws() {
        assertThatThrownBy(() ->
            seatLockService.lockSeats(
                UUID.randomUUID(), UUID.randomUUID(), List.of("A1", "A1")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Duplicate seat IDs");
    }

    // ------------------------------------------------------------------ //
    //  isLockValid()
    // ------------------------------------------------------------------ //

    @Test
    @DisplayName("isLockValid: returns true when all Redis values match userId:token")
    void isLockValid_allMatch_true() {
        UUID showId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        String token = "ABCD1234EFGH5678";
        List<String> seats = List.of("A1", "A2");

        when(redis.opsForValue()).thenReturn(valueOps);
        String expected = userId + ":" + token;
        when(valueOps.get("seat:lock:" + showId + ":A1")).thenReturn(expected);
        when(valueOps.get("seat:lock:" + showId + ":A2")).thenReturn(expected);

        assertThat(seatLockService.isLockValid(showId, userId, token, seats)).isTrue();
    }

    @Test
    @DisplayName("isLockValid: returns false when a seat lock has expired (null value)")
    void isLockValid_expiredLock_false() {
        UUID showId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        String token = "ABCD1234EFGH5678";
        List<String> seats = List.of("A1", "A2");

        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.get("seat:lock:" + showId + ":A1")).thenReturn(userId + ":" + token);
        when(valueOps.get("seat:lock:" + showId + ":A2")).thenReturn(null); // expired

        assertThat(seatLockService.isLockValid(showId, userId, token, seats)).isFalse();
    }

    @Test
    @DisplayName("isLockValid: returns false when token belongs to different user (replay attack)")
    void isLockValid_wrongUser_false() {
        UUID showId      = UUID.randomUUID();
        UUID userId      = UUID.randomUUID();
        UUID anotherUser = UUID.randomUUID();
        String token = "ABCD1234EFGH5678";
        List<String> seats = List.of("A1");

        when(redis.opsForValue()).thenReturn(valueOps);
        // Redis has a lock for anotherUser, not userId
        when(valueOps.get("seat:lock:" + showId + ":A1"))
            .thenReturn(anotherUser + ":" + token);

        assertThat(seatLockService.isLockValid(showId, userId, token, seats)).isFalse();
    }

    // ------------------------------------------------------------------ //
    //  releaseByToken()
    // ------------------------------------------------------------------ //

    @Test
    @DisplayName("releaseByToken: executes Lua release script with correct token")
    void releaseByToken_executesScript() {
        String token = "MYTOKEN123";
        when(redis.execute(any(RedisScript.class), anyList(), any(String[].class)))
            .thenReturn(1L);

        seatLockService.releaseByToken(token);

        verify(redis).execute(any(RedisScript.class), anyList(), eq(new String[]{token}));
    }

    // ------------------------------------------------------------------ //
    //  Seat count validation
    // ------------------------------------------------------------------ //

    @Test
    @DisplayName("lockSeats: enforces max 10 seats via @Size — validated in DTO layer")
    void lockSeats_tenSeats_executesScript() {
        UUID showId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        List<String> seats = List.of("A1","A2","A3","A4","A5","A6","A7","A8","A9","A10");

        when(redis.execute(any(RedisScript.class), anyList(), any(String[].class)))
            .thenReturn(1L);

        String token = seatLockService.lockSeats(showId, userId, seats);
        assertThat(token).isNotBlank();
    }
}
