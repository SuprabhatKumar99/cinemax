-- V6__fix_dummy_screen_layouts.sql

UPDATE screens
SET layout = '{
    "rows": [
        {
            "label": "A",
            "seats": [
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
            ]
        },
        {
            "label": "B",
            "seats": [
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
            ]
        },
        {
            "label": "C",
            "seats": [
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
            ]
        },
        {
            "label": "D",
            "seats": [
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
            ]
        },
        {
            "label": "E",
            "seats": [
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
            ]
        }
    ]
}'
WHERE id IN (
    '30000000-0000-0000-0000-000000000002',
    '30000000-0000-0000-0000-000000000003',
    '30000000-0000-0000-0000-000000000004',
    '30000000-0000-0000-0000-000000000005',
    '30000000-0000-0000-0000-000000000006',
    '30000000-0000-0000-0000-000000000007',
    '30000000-0000-0000-0000-000000000008',
    '30000000-0000-0000-0000-000000000009',
    '30000000-0000-0000-0000-000000000010'
);