-- ============================================================
-- CINEMAX DUMMY DATA SEEDER
-- 10 Movies + 10 Theaters + 10 Screens + 10 Shows
-- ============================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ============================================================
-- 1. MOVIES
-- ============================================================

INSERT INTO movies (
    id,
    title,
    description,
    duration_minutes,
    release_date,
    language,
    certificate,
    poster_url,
    trailer_url,
    imdb_rating,
    genres,
    cast_members,
    languages,
    status
)
VALUES

(
    '10000000-0000-0000-0000-000000000001',
    'Avengers: Secret Wars',
    'The Avengers face their greatest threat in a battle across multiple realities.',
    148,
    '2026-05-15',
    'English',
    'UA',
    'https://picsum.photos/300/450?random=1',
    'https://www.youtube.com/',
    8.8,
    '["Action","Adventure","Sci-Fi"]',
    '["Chris Evans","Tom Holland","Robert Downey Jr."]',
    '["English","Hindi"]',
    'NOW_SHOWING'
),

(
    '10000000-0000-0000-0000-000000000002',
    'The Last Kingdom',
    'A warrior returns home to defend his kingdom from an invading army.',
    132,
    '2026-04-20',
    'English',
    'UA',
    'https://picsum.photos/300/450?random=2',
    'https://www.youtube.com/',
    8.2,
    '["Action","Drama","History"]',
    '["Alexander Dreymon","Emily Cox"]',
    '["English","Hindi"]',
    'NOW_SHOWING'
),

(
    '10000000-0000-0000-0000-000000000003',
    'Midnight in Mumbai',
    'A mysterious night changes the lives of three strangers in Mumbai.',
    126,
    '2026-06-05',
    'Hindi',
    'UA',
    'https://picsum.photos/300/450?random=3',
    'https://www.youtube.com/',
    7.9,
    '["Drama","Thriller"]',
    '["Rajkummar Rao","Taapsee Pannu"]',
    '["Hindi","English"]',
    'NOW_SHOWING'
),

(
    '10000000-0000-0000-0000-000000000004',
    'Galaxy Beyond',
    'A team of astronauts discovers a mysterious planet beyond the known galaxy.',
    155,
    '2026-03-12',
    'English',
    'UA',
    'https://picsum.photos/300/450?random=4',
    'https://www.youtube.com/',
    8.5,
    '["Sci-Fi","Adventure"]',
    '["John David Washington","Zendaya"]',
    '["English","Hindi"]',
    'NOW_SHOWING'
),

(
    '10000000-0000-0000-0000-000000000005',
    'Dream House',
    'A family moves into their dream home only to discover its dark secret.',
    118,
    '2026-07-01',
    'Hindi',
    'UA',
    'https://picsum.photos/300/450?random=5',
    'https://www.youtube.com/',
    7.5,
    '["Horror","Mystery","Thriller"]',
    '["Vicky Kaushal","Kiara Advani"]',
    '["Hindi"]',
    'NOW_SHOWING'
),

(
    '10000000-0000-0000-0000-000000000006',
    'Fast Lane',
    'An underground racer gets one final chance to win the biggest race of his life.',
    121,
    '2026-02-18',
    'English',
    'UA',
    'https://picsum.photos/300/450?random=6',
    'https://www.youtube.com/',
    7.8,
    '["Action","Crime","Thriller"]',
    '["Ryan Reynolds","Ana de Armas"]',
    '["English","Hindi"]',
    'NOW_SHOWING'
),

(
    '10000000-0000-0000-0000-000000000007',
    'The Forgotten City',
    'Explorers uncover an ancient city hidden beneath the desert.',
    139,
    '2026-05-28',
    'English',
    'UA',
    'https://picsum.photos/300/450?random=7',
    'https://www.youtube.com/',
    8.1,
    '["Adventure","Mystery","Fantasy"]',
    '["Oscar Isaac","Florence Pugh"]',
    '["English"]',
    'NOW_SHOWING'
),

(
    '10000000-0000-0000-0000-000000000008',
    'Love Again',
    'Two childhood friends meet again after many years and rediscover their love.',
    115,
    '2026-07-10',
    'Hindi',
    'U',
    'https://picsum.photos/300/450?random=8',
    'https://www.youtube.com/',
    7.6,
    '["Romance","Drama"]',
    '["Ranbir Kapoor","Alia Bhatt"]',
    '["Hindi","English"]',
    'NOW_SHOWING'
),

(
    '10000000-0000-0000-0000-000000000009',
    'Shadow Protocol',
    'A secret agent must stop a global cyber attack before it is too late.',
    128,
    '2026-06-18',
    'English',
    'UA',
    'https://picsum.photos/300/450?random=9',
    'https://www.youtube.com/',
    8.0,
    '["Action","Spy","Thriller"]',
    '["Idris Elba","Rebecca Ferguson"]',
    '["English","Hindi"]',
    'NOW_SHOWING'
),

(
    '10000000-0000-0000-0000-000000000010',
    'Monsoon Stories',
    'Four interconnected stories unfold during one unforgettable monsoon.',
    110,
    '2026-07-25',
    'Hindi',
    'U',
    'https://picsum.photos/300/450?random=10',
    'https://www.youtube.com/',
    7.7,
    '["Drama","Romance"]',
    '["Ayushmann Khurrana","Radhika Apte"]',
    '["Hindi"]',
    'NOW_SHOWING'
);


-- ============================================================
-- 2. THEATERS
-- ============================================================

INSERT INTO theaters (
    id,
    name,
    city,
    locality,
    address,
    owner_id,
    active
)
VALUES

(
    '20000000-0000-0000-0000-000000000001',
    'Cinemax Siliguri',
    'Siliguri',
    'Sevoke Road',
    'Sevoke Road, Siliguri, West Bengal',
    '11111111-1111-1111-1111-111111111111',
    TRUE
),

(
    '20000000-0000-0000-0000-000000000002',
    'Cinemax Kolkata Central',
    'Kolkata',
    'Park Street',
    'Park Street, Kolkata, West Bengal',
    '11111111-1111-1111-1111-111111111111',
    TRUE
),

(
    '20000000-0000-0000-0000-000000000003',
    'Cinemax Salt Lake',
    'Kolkata',
    'Salt Lake',
    'Sector V, Salt Lake, Kolkata',
    '11111111-1111-1111-1111-111111111111',
    TRUE
),

(
    '20000000-0000-0000-0000-000000000004',
    'Cinemax Mumbai Central',
    'Mumbai',
    'Andheri',
    'Andheri West, Mumbai, Maharashtra',
    '11111111-1111-1111-1111-111111111111',
    TRUE
),

(
    '20000000-0000-0000-0000-000000000005',
    'Cinemax Delhi',
    'New Delhi',
    'Connaught Place',
    'Connaught Place, New Delhi',
    '11111111-1111-1111-1111-111111111111',
    TRUE
),

(
    '20000000-0000-0000-0000-000000000006',
    'Cinemax Bangalore',
    'Bangalore',
    'Whitefield',
    'Whitefield, Bangalore, Karnataka',
    '11111111-1111-1111-1111-111111111111',
    TRUE
),

(
    '20000000-0000-0000-0000-000000000007',
    'Cinemax Hyderabad',
    'Hyderabad',
    'Banjara Hills',
    'Banjara Hills, Hyderabad, Telangana',
    '11111111-1111-1111-1111-111111111111',
    TRUE
),

(
    '20000000-0000-0000-0000-000000000008',
    'Cinemax Pune',
    'Pune',
    'Koregaon Park',
    'Koregaon Park, Pune, Maharashtra',
    '11111111-1111-1111-1111-111111111111',
    TRUE
),

(
    '20000000-0000-0000-0000-000000000009',
    'Cinemax Chennai',
    'Chennai',
    'T Nagar',
    'T Nagar, Chennai, Tamil Nadu',
    '11111111-1111-1111-1111-111111111111',
    TRUE
),

(
    '20000000-0000-0000-0000-000000000010',
    'Cinemax Guwahati',
    'Guwahati',
    'GS Road',
    'GS Road, Guwahati, Assam',
    '11111111-1111-1111-1111-111111111111',
    TRUE
);


-- ============================================================
-- 3. SCREENS
-- 50 SEATS EACH
-- ============================================================

INSERT INTO screens (
    id,
    theater_id,
    name,
    type,
    total_seats,
    layout,
    active
)
VALUES

(
    '30000000-0000-0000-0000-000000000001',
    '20000000-0000-0000-0000-000000000001',
    'Screen 1',
    'IMAX',
    50,
    '{
        "rows": [
            {"label":"A","seats":[
                {"number":1,"type":"VIP","x":1,"y":0},
                {"number":2,"type":"VIP","x":2,"y":0},
                {"number":3,"type":"VIP","x":3,"y":0},
                {"number":4,"type":"VIP","x":4,"y":0},
                {"number":5,"type":"VIP","x":5,"y":0},
                {"number":6,"type":"VIP","x":6,"y":0},
                {"number":7,"type":"VIP","x":7,"y":0},
                {"number":8,"type":"VIP","x":8,"y":0},
                {"number":9,"type":"VIP","x":9,"y":0},
                {"number":10,"type":"VIP","x":10,"y":0}
            ]},
            {"label":"B","seats":[
                {"number":1,"type":"PREMIUM","x":1,"y":1},
                {"number":2,"type":"PREMIUM","x":2,"y":1},
                {"number":3,"type":"PREMIUM","x":3,"y":1},
                {"number":4,"type":"PREMIUM","x":4,"y":1},
                {"number":5,"type":"PREMIUM","x":5,"y":1},
                {"number":6,"type":"PREMIUM","x":6,"y":1},
                {"number":7,"type":"PREMIUM","x":7,"y":1},
                {"number":8,"type":"PREMIUM","x":8,"y":1},
                {"number":9,"type":"PREMIUM","x":9,"y":1},
                {"number":10,"type":"PREMIUM","x":10,"y":1}
            ]},
            {"label":"C","seats":[
                {"number":1,"type":"REGULAR","x":1,"y":2},
                {"number":2,"type":"REGULAR","x":2,"y":2},
                {"number":3,"type":"REGULAR","x":3,"y":2},
                {"number":4,"type":"REGULAR","x":4,"y":2},
                {"number":5,"type":"REGULAR","x":5,"y":2},
                {"number":6,"type":"REGULAR","x":6,"y":2},
                {"number":7,"type":"REGULAR","x":7,"y":2},
                {"number":8,"type":"REGULAR","x":8,"y":2},
                {"number":9,"type":"REGULAR","x":9,"y":2},
                {"number":10,"type":"REGULAR","x":10,"y":2}
            ]},
            {"label":"D","seats":[
                {"number":1,"type":"REGULAR","x":1,"y":3},
                {"number":2,"type":"REGULAR","x":2,"y":3},
                {"number":3,"type":"REGULAR","x":3,"y":3},
                {"number":4,"type":"REGULAR","x":4,"y":3},
                {"number":5,"type":"REGULAR","x":5,"y":3},
                {"number":6,"type":"REGULAR","x":6,"y":3},
                {"number":7,"type":"REGULAR","x":7,"y":3},
                {"number":8,"type":"REGULAR","x":8,"y":3},
                {"number":9,"type":"REGULAR","x":9,"y":3},
                {"number":10,"type":"REGULAR","x":10,"y":3}
            ]},
            {"label":"E","seats":[
                {"number":1,"type":"REGULAR","x":1,"y":4},
                {"number":2,"type":"REGULAR","x":2,"y":4},
                {"number":3,"type":"REGULAR","x":3,"y":4},
                {"number":4,"type":"REGULAR","x":4,"y":4},
                {"number":5,"type":"REGULAR","x":5,"y":4},
                {"number":6,"type":"REGULAR","x":6,"y":4},
                {"number":7,"type":"REGULAR","x":7,"y":4},
                {"number":8,"type":"REGULAR","x":8,"y":4},
                {"number":9,"type":"REGULAR","x":9,"y":4},
                {"number":10,"type":"REGULAR","x":10,"y":4}
            ]}
        ]
    }',
    TRUE
),

(
    '30000000-0000-0000-0000-000000000002',
    '20000000-0000-0000-0000-000000000002',
    'Screen 1',
    'DOLBY',
    50,
    '{"rows":[]}',
    TRUE
),

(
    '30000000-0000-0000-0000-000000000003',
    '20000000-0000-0000-0000-000000000003',
    'Screen 1',
    'STANDARD',
    50,
    '{"rows":[]}',
    TRUE
),

(
    '30000000-0000-0000-0000-000000000004',
    '20000000-0000-0000-0000-000000000004',
    'Screen 1',
    'IMAX',
    50,
    '{"rows":[]}',
    TRUE
),

(
    '30000000-0000-0000-0000-000000000005',
    '20000000-0000-0000-0000-000000000005',
    'Screen 1',
    'DOLBY',
    50,
    '{"rows":[]}',
    TRUE
),

(
    '30000000-0000-0000-0000-000000000006',
    '20000000-0000-0000-0000-000000000006',
    'Screen 1',
    'STANDARD',
    50,
    '{"rows":[]}',
    TRUE
),

(
    '30000000-0000-0000-0000-000000000007',
    '20000000-0000-0000-0000-000000000007',
    'Screen 1',
    'STANDARD',
    50,
    '{"rows":[]}',
    TRUE
),

(
    '30000000-0000-0000-0000-000000000008',
    '20000000-0000-0000-0000-000000000008',
    'Screen 1',
    'STANDARD',
    50,
    '{"rows":[]}',
    TRUE
),

(
    '30000000-0000-0000-0000-000000000009',
    '20000000-0000-0000-0000-000000000009',
    'Screen 1',
    'STANDARD',
    50,
    '{"rows":[]}',
    TRUE
),

(
    '30000000-0000-0000-0000-000000000010',
    '20000000-0000-0000-0000-000000000010',
    'Screen 1',
    'STANDARD',
    50,
    '{"rows":[]}',
    TRUE
);


-- ============================================================
-- 4. SHOWS
-- ============================================================
-- Each show uses a different screen, so no overlap constraint
-- can cause a conflict.
--
-- Times are relative to NOW(), so they remain future shows.
-- ============================================================

INSERT INTO shows (
    id,
    movie_id,
    screen_id,
    start_time,
    end_time,
    language,
    subtitle_language,
    pricing,
    available_seats,
    status
)
VALUES

(
    '40000000-0000-0000-0000-000000000001',
    '10000000-0000-0000-0000-000000000001',
    '30000000-0000-0000-0000-000000000001',
    CURRENT_TIMESTAMP + INTERVAL '1 day',
    CURRENT_TIMESTAMP + INTERVAL '1 day 2 hours 58 minutes',
    'English',
    'Hindi',
    '{"REGULAR":180,"PREMIUM":280,"VIP":450}',
    50,
    'OPEN'
),

(
    '40000000-0000-0000-0000-000000000002',
    '10000000-0000-0000-0000-000000000002',
    '30000000-0000-0000-0000-000000000002',
    CURRENT_TIMESTAMP + INTERVAL '1 day 3 hours',
    CURRENT_TIMESTAMP + INTERVAL '1 day 5 hours 42 minutes',
    'English',
    'Hindi',
    '{"REGULAR":180,"PREMIUM":280,"VIP":450}',
    50,
    'OPEN'
),

(
    '40000000-0000-0000-0000-000000000003',
    '10000000-0000-0000-0000-000000000003',
    '30000000-0000-0000-0000-000000000003',
    CURRENT_TIMESTAMP + INTERVAL '1 day 6 hours',
    CURRENT_TIMESTAMP + INTERVAL '1 day 8 hours 6 minutes',
    'Hindi',
    'English',
    '{"REGULAR":160,"PREMIUM":250,"VIP":400}',
    50,
    'OPEN'
),

(
    '40000000-0000-0000-0000-000000000004',
    '10000000-0000-0000-0000-000000000004',
    '30000000-0000-0000-0000-000000000004',
    CURRENT_TIMESTAMP + INTERVAL '1 day 9 hours',
    CURRENT_TIMESTAMP + INTERVAL '1 day 11 hours 35 minutes',
    'English',
    'Hindi',
    '{"REGULAR":200,"PREMIUM":320,"VIP":500}',
    50,
    'OPEN'
),

(
    '40000000-0000-0000-0000-000000000005',
    '10000000-0000-0000-0000-000000000005',
    '30000000-0000-0000-0000-000000000005',
    CURRENT_TIMESTAMP + INTERVAL '1 day 12 hours',
    CURRENT_TIMESTAMP + INTERVAL '1 day 14 hours 28 minutes',
    'Hindi',
    'English',
    '{"REGULAR":160,"PREMIUM":250,"VIP":400}',
    50,
    'OPEN'
),

(
    '40000000-0000-0000-0000-000000000006',
    '10000000-0000-0000-0000-000000000006',
    '30000000-0000-0000-0000-000000000006',
    CURRENT_TIMESTAMP + INTERVAL '2 days',
    CURRENT_TIMESTAMP + INTERVAL '2 days 2 hours 31 minutes',
    'English',
    'Hindi',
    '{"REGULAR":180,"PREMIUM":280,"VIP":450}',
    50,
    'OPEN'
),

(
    '40000000-0000-0000-0000-000000000007',
    '10000000-0000-0000-0000-000000000007',
    '30000000-0000-0000-0000-000000000007',
    CURRENT_TIMESTAMP + INTERVAL '2 days 3 hours',
    CURRENT_TIMESTAMP + INTERVAL '2 days 5 hours 19 minutes',
    'English',
    'Hindi',
    '{"REGULAR":180,"PREMIUM":280,"VIP":450}',
    50,
    'OPEN'
),

(
    '40000000-0000-0000-0000-000000000008',
    '10000000-0000-0000-0000-000000000008',
    '30000000-0000-0000-0000-000000000008',
    CURRENT_TIMESTAMP + INTERVAL '2 days 6 hours',
    CURRENT_TIMESTAMP + INTERVAL '2 days 8 hours 15 minutes',
    'Hindi',
    'English',
    '{"REGULAR":160,"PREMIUM":250,"VIP":400}',
    50,
    'OPEN'
),

(
    '40000000-0000-0000-0000-000000000009',
    '10000000-0000-0000-0000-000000000009',
    '30000000-0000-0000-0000-000000000009',
    CURRENT_TIMESTAMP + INTERVAL '2 days 9 hours',
    CURRENT_TIMESTAMP + INTERVAL '2 days 11 hours 8 minutes',
    'English',
    'Hindi',
    '{"REGULAR":180,"PREMIUM":280,"VIP":450}',
    50,
    'OPEN'
),

(
    '40000000-0000-0000-0000-000000000010',
    '10000000-0000-0000-0000-000000000010',
    '30000000-0000-0000-0000-000000000010',
    CURRENT_TIMESTAMP + INTERVAL '2 days 12 hours',
    CURRENT_TIMESTAMP + INTERVAL '2 days 14 hours 10 minutes',
    'Hindi',
    'English',
    '{"REGULAR":160,"PREMIUM":250,"VIP":400}',
    50,
    'OPEN'
);


-- ============================================================
-- VERIFY
-- ============================================================

SELECT 'movies' AS table_name, COUNT(*) AS count FROM movies
UNION ALL
SELECT 'theaters', COUNT(*) FROM theaters
UNION ALL
SELECT 'screens', COUNT(*) FROM screens
UNION ALL
SELECT 'shows', COUNT(*) FROM shows;