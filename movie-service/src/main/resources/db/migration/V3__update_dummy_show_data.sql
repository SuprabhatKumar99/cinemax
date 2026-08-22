-- V5__update_dummy_show_data.sql

UPDATE shows
SET
    start_time = CURRENT_TIMESTAMP + INTERVAL '1 hour',
    end_time = CURRENT_TIMESTAMP + INTERVAL '3 hours',
    status = 'OPEN',
    available_seats = 50
WHERE id = '40000000-0000-0000-0000-000000000001';

UPDATE shows
SET
    start_time = CURRENT_TIMESTAMP + INTERVAL '4 hours',
    end_time = CURRENT_TIMESTAMP + INTERVAL '6 hours',
    status = 'OPEN',
    available_seats = 50
WHERE id = '40000000-0000-0000-0000-000000000002';

UPDATE shows
SET
    start_time = CURRENT_TIMESTAMP + INTERVAL '7 hours',
    end_time = CURRENT_TIMESTAMP + INTERVAL '9 hours',
    status = 'OPEN',
    available_seats = 50
WHERE id = '40000000-0000-0000-0000-000000000003';

UPDATE shows
SET
    start_time = CURRENT_TIMESTAMP + INTERVAL '10 hours',
    end_time = CURRENT_TIMESTAMP + INTERVAL '12 hours',
    status = 'OPEN',
    available_seats = 50
WHERE id = '40000000-0000-0000-0000-000000000004';

UPDATE shows
SET
    start_time = CURRENT_TIMESTAMP + INTERVAL '13 hours',
    end_time = CURRENT_TIMESTAMP + INTERVAL '15 hours',
    status = 'OPEN',
    available_seats = 50
WHERE id = '40000000-0000-0000-0000-000000000005';

UPDATE shows
SET
    start_time = CURRENT_TIMESTAMP + INTERVAL '1 day 1 hour',
    end_time = CURRENT_TIMESTAMP + INTERVAL '1 day 3 hours',
    status = 'OPEN',
    available_seats = 50
WHERE id = '40000000-0000-0000-0000-000000000006';

UPDATE shows
SET
    start_time = CURRENT_TIMESTAMP + INTERVAL '1 day 4 hours',
    end_time = CURRENT_TIMESTAMP + INTERVAL '1 day 6 hours',
    status = 'OPEN',
    available_seats = 50
WHERE id = '40000000-0000-0000-0000-000000000007';

-- Love Again
UPDATE shows
SET
    start_time = CURRENT_TIMESTAMP + INTERVAL '2 hours',
    end_time = CURRENT_TIMESTAMP + INTERVAL '4 hours',
    language = 'Hindi',
    subtitle_language = 'English',
    status = 'OPEN',
    available_seats = 50
WHERE id = '40000000-0000-0000-0000-000000000008';

UPDATE shows
SET
    start_time = CURRENT_TIMESTAMP + INTERVAL '1 day 7 hours',
    end_time = CURRENT_TIMESTAMP + INTERVAL '1 day 9 hours',
    status = 'OPEN',
    available_seats = 50
WHERE id = '40000000-0000-0000-0000-000000000009';

UPDATE shows
SET
    start_time = CURRENT_TIMESTAMP + INTERVAL '1 day 10 hours',
    end_time = CURRENT_TIMESTAMP + INTERVAL '1 day 12 hours',
    status = 'OPEN',
    available_seats = 50
WHERE id = '40000000-0000-0000-0000-000000000010';