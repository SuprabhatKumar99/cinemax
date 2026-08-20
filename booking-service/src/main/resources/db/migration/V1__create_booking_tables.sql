-- V1__create_booking_service_tables.sql

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ─── bookings ─────────────────────────────────────────────────────────────────

CREATE TABLE bookings (
    id              UUID         NOT NULL DEFAULT gen_random_uuid(),
    booking_ref     VARCHAR(12)  NOT NULL,
    user_id         UUID         NOT NULL,
    show_id         UUID         NOT NULL,
    show_snapshot   JSONB        NOT NULL,
    total_amount    NUMERIC(10,2) NOT NULL CHECK (total_amount >= 0),
    convenience_fee NUMERIC(10,2) DEFAULT 0,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    qr_code_url     TEXT,
    expires_at      TIMESTAMPTZ  NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT pk_bookings       PRIMARY KEY (id),
    CONSTRAINT uq_booking_ref    UNIQUE (booking_ref),
    CONSTRAINT chk_booking_status CHECK (
        status IN ('PENDING','CONFIRMED','CANCELLED','EXPIRED')
    )
);

CREATE INDEX idx_bookings_user    ON bookings (user_id);
CREATE INDEX idx_bookings_show    ON bookings (show_id);
CREATE INDEX idx_bookings_status  ON bookings (status);
CREATE INDEX idx_bookings_ref     ON bookings (booking_ref);
CREATE INDEX idx_bookings_expires ON bookings (expires_at) WHERE status = 'PENDING';

-- ─── booked_seats ─────────────────────────────────────────────────────────────

CREATE TABLE booked_seats (
    id          UUID         NOT NULL DEFAULT gen_random_uuid(),
    booking_id  UUID         NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    show_id     UUID         NOT NULL,
    seat_id     VARCHAR(10)  NOT NULL,
    seat_type   VARCHAR(20)  NOT NULL,
    row_label   VARCHAR(5),
    seat_number INT,
    price       NUMERIC(10,2) NOT NULL,

    CONSTRAINT pk_booked_seats         PRIMARY KEY (id),
    CONSTRAINT uq_booked_seat_per_show UNIQUE (show_id, seat_id)
    -- This DB-level unique constraint is the last line of defence
    -- against double-booking (behind Redis lock + service check)
);

CREATE INDEX idx_booked_seat_booking ON booked_seats (booking_id);
CREATE INDEX idx_booked_seat_show    ON booked_seats (show_id);

-- ─── payments ─────────────────────────────────────────────────────────────────

CREATE TABLE payments (
    id                   UUID          NOT NULL DEFAULT gen_random_uuid(),
    booking_id           UUID          NOT NULL REFERENCES bookings(id),
    user_id              UUID          NOT NULL,
    amount               NUMERIC(10,2) NOT NULL,
    currency             VARCHAR(5)    NOT NULL DEFAULT 'INR',
    gateway_order_id     VARCHAR(100),
    gateway_payment_id   VARCHAR(100),
    gateway_signature    VARCHAR(255),
    status               VARCHAR(20)   NOT NULL DEFAULT 'CREATED',
    failure_reason       TEXT,
    attempt_count        INT           NOT NULL DEFAULT 0,
    created_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT pk_payments       PRIMARY KEY (id),
    CONSTRAINT chk_payment_status CHECK (
        status IN ('CREATED','ATTEMPTED','CAPTURED','FAILED','REFUNDED')
    )
);

CREATE INDEX idx_payments_booking    ON payments (booking_id);
CREATE INDEX idx_payments_order_id   ON payments (gateway_order_id);
CREATE INDEX idx_payments_payment_id ON payments (gateway_payment_id);

-- ─── Triggers ─────────────────────────────────────────────────────────────────

CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN NEW.updated_at = now(); RETURN NEW; END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_bookings_updated_at
    BEFORE UPDATE ON bookings FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER trg_payments_updated_at
    BEFORE UPDATE ON payments FOR EACH ROW EXECUTE FUNCTION set_updated_at();
