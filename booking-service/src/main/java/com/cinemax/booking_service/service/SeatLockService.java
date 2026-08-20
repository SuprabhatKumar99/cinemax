package com.cinemax.booking_service.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import com.cinemax.booking_service.exception.SeatLockException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * All seat locking operations use Lua scripts executed atomically on Redis.
 * This guarantees no two concurrent requests can lock the same seat — even
 * under high concurrency — without needing a distributed lock on top.
 *
 * Key schema:
 *   seat:lock:{showId}:{seatId}  →  {userId}:{lockToken}   (TTL = seatLockTtlSeconds)
 *   booking:lock:{lockToken}     →  {showId}:{seatIds...}  (TTL = seatLockTtlSeconds)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SeatLockService {

    private final StringRedisTemplate redis;

    @Value("${seat-lock.ttl-seconds:300}")
    private long seatLockTtlSeconds;

    // ------------------------------------------------------------------ //
    //  Lua script: lock N seats atomically
    //  Returns 1 if all seats locked, 0 if any seat was already taken.
    //  If any seat is already locked the script does NOT lock any seat
    //  (all-or-nothing semantics).
    // ------------------------------------------------------------------ //
    private static final RedisScript<Long> LOCK_SEATS_SCRIPT = RedisScript.of(
        """
        local showId   = ARGV[1]
        local userId   = ARGV[2]
        local token    = ARGV[3]
        local ttl      = tonumber(ARGV[4])
        local seats    = {}
        for i = 5, #ARGV do seats[#seats+1] = ARGV[i] end

        -- Phase 1: check all seats are free
        for _, seatId in ipairs(seats) do
            local key = "seat:lock:" .. showId .. ":" .. seatId
            if redis.call("EXISTS", key) == 1 then
                return 0   -- seat already locked/booked
            end
        end

        -- Phase 2: lock all seats
        for _, seatId in ipairs(seats) do
            local key = "seat:lock:" .. showId .. ":" .. seatId
            redis.call("SET", key, userId .. ":" .. token, "EX", ttl)
        end

        -- Phase 3: store reverse mapping token → seats (for release)
        local tokenKey = "booking:lock:" .. token
        redis.call("DEL", tokenKey)
        redis.call("RPUSH", tokenKey, showId)
        for _, seatId in ipairs(seats) do
            redis.call("RPUSH", tokenKey, seatId)
        end
        redis.call("EXPIRE", tokenKey, ttl)

        return 1
        """,
        Long.class
    );

    // ------------------------------------------------------------------ //
    //  Lua script: release seats by lock token
    //  Only releases seats that belong to the given token — prevents a user
    //  releasing seats locked by someone else.
    // ------------------------------------------------------------------ //
    private static final RedisScript<Long> RELEASE_BY_TOKEN_SCRIPT = RedisScript.of(
        """
        local token    = ARGV[1]
        local tokenKey = "booking:lock:" .. token
        local data     = redis.call("LRANGE", tokenKey, 0, -1)

        if #data == 0 then return 0 end

        local showId = data[1]
        for i = 2, #data do
            local key = "seat:lock:" .. showId .. ":" .. data[i]
            redis.call("DEL", key)
        end
        redis.call("DEL", tokenKey)
        return 1
        """,
        Long.class
    );

    // ------------------------------------------------------------------ //
    //  Public API
    // ------------------------------------------------------------------ //

    /**
     * Attempt to lock the requested seats for the given user.
     * Returns a lock token on success, throws SeatLockException on conflict.
     */
    public String lockSeats(UUID showId, UUID userId, List<String> seatIds) {
        validateSeatCount(seatIds);

        String token = generateToken();
        List<String> scriptArgs = buildLockArgs(showId, userId, token, seatIds);

        Long result = redis.execute(
            LOCK_SEATS_SCRIPT,
            Collections.emptyList(),   // no KEYS[] — keys embedded in ARGV for cluster compat
            scriptArgs.toArray(String[]::new)
        );

        if (result == null || result == 0L) {
            log.warn("Seat lock failed — showId={}, userId={}, seats={}", showId, userId, seatIds);
            throw new SeatLockException(
                "One or more selected seats are no longer available: " + seatIds);
        }

        log.info("Seats locked — showId={}, userId={}, seats={}, token={}", showId, userId, seatIds, token);
        return token;
    }

    /**
     * Verify a lock token is still valid and belongs to the expected user + show.
     * Called before creating the booking record to prevent token replay attacks.
     */
    public boolean isLockValid(UUID showId, UUID userId, String token, List<String> seatIds) {
        for (String seatId : seatIds) {
            String key   = seatLockKey(showId, seatId);
            String value = redis.opsForValue().get(key);
            String expected = userId + ":" + token;
            if (!expected.equals(value)) {
                log.warn("Lock validation failed — showId={}, seatId={}, expected={}, got={}",
                         showId, seatId, expected, value);
                return false;
            }
        }
        return true;
    }

    /**
     * Release all seats associated with a lock token.
     * Called on: payment failure, booking expiry, manual cancellation.
     */
    public void releaseByToken(String token) {
        Long released = redis.execute(
            RELEASE_BY_TOKEN_SCRIPT,
            Collections.emptyList(),
            token
        );
        log.info("Seats released — token={}, result={}", token, released);
    }

    /**
     * Release a specific set of seats directly (used by the expiry scheduler).
     */
    public void releaseSeats(UUID showId, List<String> seatIds) {
        seatIds.forEach(seatId ->
            redis.delete(seatLockKey(showId, seatId))
        );
        log.info("Seats force-released — showId={}, seats={}", showId, seatIds);
    }

    /**
     * Check availability of all seats for a show.
     * Returns a map: seatId → AvailabilityState (AVAILABLE or LOCKED).
     * BOOKED state is resolved by joining with the DB in SeatAvailabilityService.
     */
    public Map<String, AvailabilityState> getLockedSeats(UUID showId, List<String> allSeatIds) {
        Map<String, AvailabilityState> result = new LinkedHashMap<>();

        // Pipeline all GET commands in one round-trip
        List<Object> values = redis.executePipelined((RedisCallback<Object>) conn -> {
            allSeatIds.forEach(seatId ->
                conn.stringCommands().get(seatLockKey(showId, seatId).getBytes())
            );
            return null;
        });

        for (int i = 0; i < allSeatIds.size(); i++) {
            result.put(
                allSeatIds.get(i),
                values.get(i) != null ? AvailabilityState.LOCKED : AvailabilityState.AVAILABLE
            );
        }
        return result;
    }

    public long getLockTtlSeconds() { return seatLockTtlSeconds; }

    // ------------------------------------------------------------------ //
    //  Helpers
    // ------------------------------------------------------------------ //

    private String seatLockKey(UUID showId, String seatId) {
        return "seat:lock:" + showId + ":" + seatId;
    }

    private String generateToken() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }

    private void validateSeatCount(List<String> seatIds) {
        if (seatIds == null || seatIds.isEmpty()) {
            throw new IllegalArgumentException("At least one seat must be selected");
        }
        if (seatIds.size() != new HashSet<>(seatIds).size()) {
            throw new IllegalArgumentException("Duplicate seat IDs in request");
        }
    }

    private List<String> buildLockArgs(UUID showId, UUID userId, String token, List<String> seatIds) {
        List<String> args = new ArrayList<>();
        args.add(showId.toString());
        args.add(userId.toString());
        args.add(token);
        args.add(String.valueOf(seatLockTtlSeconds));
        args.addAll(seatIds);
        return args;
    }

    // Re-export the enum so callers in this package can use it
    public enum AvailabilityState { AVAILABLE, LOCKED, BOOKED }
}
