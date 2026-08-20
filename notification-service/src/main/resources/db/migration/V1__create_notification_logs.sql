-- V1__create_notification_logs.sql

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE notification_logs (
    id                  UUID         NOT NULL DEFAULT gen_random_uuid(),
    user_id             UUID         NOT NULL,
    booking_id          UUID,
    notification_type   VARCHAR(30)  NOT NULL,
    channel             VARCHAR(10)  NOT NULL,
    recipient           VARCHAR(200) NOT NULL,
    subject             VARCHAR(300),
    status              VARCHAR(20)  NOT NULL DEFAULT 'SENT',
    error_message       TEXT,
    retry_count         INT          NOT NULL DEFAULT 0,
    sent_at             TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT pk_notification_logs  PRIMARY KEY (id),
    CONSTRAINT chk_notif_type CHECK (
        notification_type IN ('BOOKING_CONFIRMED','BOOKING_CANCELLED',
                              'PAYMENT_FAILED','SHOW_REMINDER','OFFER_PROMOTION')
    ),
    CONSTRAINT chk_notif_channel CHECK (channel IN ('EMAIL','SMS')),
    CONSTRAINT chk_notif_status  CHECK (status IN ('SENT','FAILED','RETRYING'))
);

CREATE INDEX idx_notif_user    ON notification_logs (user_id);
CREATE INDEX idx_notif_booking ON notification_logs (booking_id);
CREATE INDEX idx_notif_type    ON notification_logs (notification_type);
CREATE INDEX idx_notif_status  ON notification_logs (status) WHERE status = 'FAILED';
CREATE INDEX idx_notif_sent_at ON notification_logs (sent_at);
