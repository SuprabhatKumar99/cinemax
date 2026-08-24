-- CinemaX Auth Service — STAFF role
-- Safe for existing installations.

ALTER TABLE users
    DROP CONSTRAINT IF EXISTS chk_users_role;

ALTER TABLE users
    ADD CONSTRAINT chk_users_role
    CHECK (role IN ('CUSTOMER', 'THEATER_OWNER', 'STAFF', 'ADMIN'));

CREATE INDEX IF NOT EXISTS idx_users_role_enabled
    ON users (role, enabled);
