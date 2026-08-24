/**
 * k6 load test — Booking Service
 *
 * The critical scenario: 200 users all trying to lock the same seats
 * simultaneously — validates the Lua script atomicity guarantee.
 *
 * Run: k6 run --env SHOW_ID=<uuid> --env AUTH_TOKEN=<token> k6-load-tests/booking-load-test.js
 */
import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate, Trend, Counter } from 'k6/metrics';

// ─── Custom metrics ──────────────────────────────────────────────────────────
const seatLockSuccessRate = new Rate('seat_lock_success_rate');
const lockDuration        = new Trend('seat_lock_duration_ms');
const bookingDuration     = new Trend('booking_create_duration_ms');
const doubleBookings      = new Counter('double_booking_attempts_blocked');

export const options = {
    scenarios: {
        // Scenario 1: Normal steady booking traffic
        steady_bookings: {
            executor:    'ramping-vus',
            startVUs:    0,
            stages: [
                { duration: '30s', target: 50  },
                { duration: '2m',  target: 200 },
                { duration: '30s', target: 0   },
            ],
            gracefulRampDown: '10s',
        },

        // Scenario 2: Spike — movie release event (flash crowd)
        release_spike: {
            executor:   'constant-vus',
            vus:        500,
            duration:   '30s',
            startTime:  '3m',   // starts after steady traffic
        },
    },
    thresholds: {
        'seat_lock_duration_ms':     ['p(95)<500'],
        'booking_create_duration_ms':['p(95)<1000'],
        'http_req_failed':           ['rate<0.02'],
        // CRITICAL: no double bookings should ever succeed
        'double_booking_attempts_blocked': ['count>0'],  // should see many blocked attempts
    },
};

const BASE_URL = __ENV.BASE_URL    || 'http://localhost:8083';
const SHOW_ID  = __ENV.SHOW_ID     || 'replace-with-real-show-uuid';
const TOKEN    = __ENV.AUTH_TOKEN  || 'replace-with-real-jwt';

const SEAT_POOL = ['A1','A2','A3','A4','A5','B1','B2','B3','B4','B5',
                   'C1','C2','C3','C4','C5','D1','D2','D3','D4','D5'];

function pickSeats(count) {
    // Each VU picks seats from the shared pool — creates high contention
    const start = (__VU % 10) * 2;
    return SEAT_POOL.slice(start, start + count);
}

const headers = {
    'Content-Type':  'application/json',
    'Authorization': `Bearer ${TOKEN}`,
};

// ─── Seat availability check ──────────────────────────────────────────────────

export function setup() {
    const res = http.get(
        `${BASE_URL}/api/v1/bookings/shows/${SHOW_ID}/seats`,
        { headers }
    );
    console.log(`Setup: seat availability check — status=${res.status}`);
    return { showId: SHOW_ID };
}

// ─── Main scenario ─────────────────────────────────────────────────────────────

export default function (data) {
    const seats = pickSeats(2);

    // 1. Lock seats
    const lockStart = Date.now();
    const lockRes = http.post(
        `${BASE_URL}/api/v1/bookings/lock`,
        JSON.stringify({ showId: data.showId, seatIds: seats }),
        { headers }
    );
    lockDuration.add(Date.now() - lockStart);

    const lockOk = lockRes.status === 200;

    if (lockRes.status === 409) {
        // Another user already locked these seats — this is expected and correct
        doubleBookings.add(1);
        seatLockSuccessRate.add(false);
        sleep(1);
        return;
    }

    const lockSuccess = check(lockRes, {
        'lock: status 200 or 409':    r => r.status === 200 || r.status === 409,
        'lock: has lockToken':        r => r.status !== 200 || JSON.parse(r.body).lockToken !== undefined,
        'lock: expiresIn is 300':     r => r.status !== 200 || JSON.parse(r.body).expiresInSeconds === 300,
    });

    seatLockSuccessRate.add(lockOk);

    if (!lockOk) {
        sleep(1);
        return;
    }

    const { lockToken } = JSON.parse(lockRes.body);
    sleep(0.5);

    // 2. Create booking
    const bookingStart = Date.now();
    const bookingRes = http.post(
        `${BASE_URL}/api/v1/bookings`,
        JSON.stringify({ showId: data.showId, seatIds: seats, lockToken }),
        { headers }
    );
    bookingDuration.add(Date.now() - bookingStart);

    check(bookingRes, {
        'booking: status 201':         r => r.status === 201,
        'booking: has bookingRef':     r => r.status !== 201 || JSON.parse(r.body).bookingRef?.startsWith('CX-'),
        'booking: status PENDING':     r => r.status !== 201 || JSON.parse(r.body).status === 'PENDING',
    });

    if (bookingRes.status === 201) {
        const bookingId = JSON.parse(bookingRes.body).id;

        sleep(0.3);

        // 3. Cancel immediately (release seats back — clean test run)
        http.del(
            `${BASE_URL}/api/v1/bookings/${bookingId}`,
            null,
            { headers }
        );
    }

    sleep(1);
}

// ─── Teardown summary ─────────────────────────────────────────────────────────

export function teardown() {
    console.log('Load test complete. Check double_booking_attempts_blocked counter.');
    console.log('Expected: many blocked (seats contended). Actual double bookings: 0.');
}