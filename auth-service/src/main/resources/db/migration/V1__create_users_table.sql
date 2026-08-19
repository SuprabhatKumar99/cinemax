-- V1__create_users_table.sql
-- CinemaX Auth Service — initial schema

CREATE EXTENSION IF NOT EXISTS "pgcrypto";   -- for gen_random_uuid()

CREATE TABLE users (
    id           UUID         NOT NULL DEFAULT gen_random_uuid(),
    email        VARCHAR(100) NOT NULL,
    password     VARCHAR(255),                -- NULL for OAuth users
    name         VARCHAR(50)  NOT NULL,
    phone        VARCHAR(15),
    role         VARCHAR(20)  NOT NULL DEFAULT 'CUSTOMER',
    provider     VARCHAR(20)  NOT NULL DEFAULT 'LOCAL',
    provider_id  VARCHAR(255),
    enabled      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT chk_users_role     CHECK (role     IN ('CUSTOMER','THEATER_OWNER','ADMIN')),
    CONSTRAINT chk_users_provider CHECK (provider IN ('LOCAL','GOOGLE','GITHUB'))
);

CREATE INDEX idx_users_email    ON users (email);
CREATE INDEX idx_users_provider ON users (provider, provider_id);

-- Auto-update updated_at on row change
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
