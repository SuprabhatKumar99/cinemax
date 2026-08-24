/**
 * k6 load test — Auth Service
 *
 * Simulates 500 concurrent users registering and logging in.
 * Run: k6 run --out json=results/auth.json k6-load-tests/auth-load-test.js
 */
import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate, Trend, Counter } from 'k6/metrics';

// ─── Custom metrics ──────────────────────────────────────────────────────────
const loginSuccessRate  = new Rate('login_success_rate');
const registerDuration  = new Trend('register_duration_ms');
const loginDuration     = new Trend('login_duration_ms');
const failedLogins      = new Counter('failed_logins');

// ─── Test configuration ───────────────────────────────────────────────────────
export const options = {
    stages: [
        { duration: '30s', target: 100  },   // ramp up to 100 users
        { duration: '1m',  target: 500  },   // ramp up to 500 users
        { duration: '2m',  target: 500  },   // hold at 500 concurrent
        { duration: '30s', target: 0    },   // ramp down
    ],
    thresholds: {
        // 95th percentile login must be under 800ms
        'login_duration_ms':    ['p(95)<800'],
        // 95th percentile register must be under 1200ms (BCrypt cost 12)
        'register_duration_ms': ['p(95)<1200'],
        // At least 99% of logins must succeed
        'login_success_rate':   ['rate>0.99'],
        // HTTP error rate must be under 1%
        'http_req_failed':      ['rate<0.01'],
    },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8081';

// ─── Helpers ─────────────────────────────────────────────────────────────────

function randomEmail() {
    return `user_${__VU}_${Date.now()}@loadtest.com`;
}

// ─── Main scenario ────────────────────────────────────────────────────────────

export default function () {
    const email    = randomEmail();
    const password = 'LoadTest@1234';

    // 1. Register
    const registerStart = Date.now();
    const registerRes = http.post(
        `${BASE_URL}/api/v1/auth/register`,
        JSON.stringify({ email, password, name: 'Load Test User', phone: '9876543210' }),
        { headers: { 'Content-Type': 'application/json' } }
    );
    registerDuration.add(Date.now() - registerStart);

    check(registerRes, {
        'register: status 201':         r => r.status === 201,
        'register: has accessToken':    r => JSON.parse(r.body).accessToken !== undefined,
        'register: has refreshToken':   r => JSON.parse(r.body).refreshToken !== undefined,
    });

    sleep(0.5);

    // 2. Login with same credentials
    const loginStart = Date.now();
    const loginRes = http.post(
        `${BASE_URL}/api/v1/auth/login`,
        JSON.stringify({ email, password }),
        { headers: { 'Content-Type': 'application/json' } }
    );
    loginDuration.add(Date.now() - loginStart);

    const loginOk = check(loginRes, {
        'login: status 200':          r => r.status === 200,
        'login: has accessToken':     r => JSON.parse(r.body).accessToken !== undefined,
        'login: role is CUSTOMER':    r => JSON.parse(r.body).user?.role === 'CUSTOMER',
    });

    loginSuccessRate.add(loginOk);
    if (!loginOk) failedLogins.add(1);

    if (loginOk) {
        const token = JSON.parse(loginRes.body).accessToken;

        sleep(0.2);

        // 3. Fetch profile
        const meRes = http.get(
            `${BASE_URL}/api/v1/auth/me`,
            { headers: { Authorization: `Bearer ${token}` } }
        );

        check(meRes, {
            'me: status 200':         r => r.status === 200,
            'me: email matches':      r => JSON.parse(r.body).email === email,
        });

        sleep(0.3);

        // 4. Refresh token
        const refreshToken = JSON.parse(loginRes.body).refreshToken;
        const refreshRes = http.post(
            `${BASE_URL}/api/v1/auth/refresh`,
            JSON.stringify({ refreshToken }),
            { headers: { 'Content-Type': 'application/json' } }
        );

        check(refreshRes, {
            'refresh: status 200':    r => r.status === 200,
            'refresh: new token':     r => JSON.parse(r.body).accessToken !== undefined,
        });
    }

    sleep(1);
}