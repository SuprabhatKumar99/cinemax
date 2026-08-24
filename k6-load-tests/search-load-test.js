/**
 * k6 load test — Movie Search (Elasticsearch)
 *
 * Validates search latency stays under 100ms p95 for 1000 concurrent users.
 * Run: k6 run k6-load-tests/search-load-test.js
 */
import http from 'k6/http';
import { check, sleep } from 'k6';
import { Trend, Rate } from 'k6/metrics';

const searchDuration     = new Trend('search_duration_ms');
const autocompleteDuration = new Trend('autocomplete_duration_ms');
const cacheHitRate       = new Rate('cache_hit_rate');

export const options = {
    stages: [
        { duration: '30s', target: 200  },
        { duration: '2m',  target: 1000 },
        { duration: '1m',  target: 1000 },
        { duration: '30s', target: 0    },
    ],
    thresholds: {
        // Elasticsearch search must be sub-100ms at p95
        'search_duration_ms':      ['p(95)<100', 'p(99)<200'],
        'autocomplete_duration_ms':['p(95)<50'],
        'http_req_failed':         ['rate<0.01'],
    },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8082';

const SEARCH_QUERIES = [
    'inception', 'nolan', 'action', 'hindi', 'comedy',
    'stree', 'dune', 'oppenheimer', 'thriller', 'marvel',
    'bollywood', 'sci-fi', 'drama', 'pushpa', 'kalki',
];

const AUTOCOMPLETE_PREFIXES = [
    'inc', 'op', 'str', 'dun', 'pus', 'kal', 'bol', 'mar',
];

export default function () {
    const query = SEARCH_QUERIES[Math.floor(Math.random() * SEARCH_QUERIES.length)];

    // 1. Full-text search
    const searchStart = Date.now();
    const searchRes = http.get(
        `${BASE_URL}/api/v1/movies/search?q=${encodeURIComponent(query)}&nowShowing=true&from=0&size=10`
    );
    const elapsed = Date.now() - searchStart;
    searchDuration.add(elapsed);

    // Cache hit = response under 10ms (Redis served it)
    cacheHitRate.add(elapsed < 10);

    check(searchRes, {
        'search: status 200':    r => r.status === 200,
        'search: returns array': r => Array.isArray(JSON.parse(r.body)),
    });

    sleep(0.2);

    // 2. Autocomplete
    const prefix = AUTOCOMPLETE_PREFIXES[Math.floor(Math.random() * AUTOCOMPLETE_PREFIXES.length)];
    const acStart = Date.now();
    const acRes = http.get(
        `${BASE_URL}/api/v1/movies/search/autocomplete?q=${prefix}&size=5`
    );
    autocompleteDuration.add(Date.now() - acStart);

    check(acRes, {
        'autocomplete: status 200':    r => r.status === 200,
        'autocomplete: max 5 results': r => JSON.parse(r.body).length <= 5,
    });

    sleep(0.5);
}