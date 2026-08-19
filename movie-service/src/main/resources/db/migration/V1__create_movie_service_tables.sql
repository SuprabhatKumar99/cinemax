-- V1__create_movie_service_tables.sql

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ─── movies ──────────────────────────────────────────────────────────────────

CREATE TABLE movies (
    id               UUID         NOT NULL DEFAULT gen_random_uuid(),
    title            VARCHAR(200) NOT NULL,
    description      TEXT,
    duration_minutes INT          NOT NULL CHECK (duration_minutes > 0),
    release_date     DATE,
    language         VARCHAR(10),
    certificate      VARCHAR(10),
    poster_url       TEXT,
    trailer_url      TEXT,
    imdb_rating      NUMERIC(3,1) CHECK (imdb_rating BETWEEN 0 AND 10),
    genres           JSONB        NOT NULL DEFAULT '[]',
    cast_members     JSONB        NOT NULL DEFAULT '[]',
    languages        JSONB        NOT NULL DEFAULT '[]',
    status           VARCHAR(20)  NOT NULL DEFAULT 'COMING_SOON',
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT pk_movies PRIMARY KEY (id),
    CONSTRAINT chk_movies_status CHECK (status IN ('COMING_SOON','NOW_SHOWING','ENDED'))
);

CREATE INDEX idx_movies_title        ON movies (title);
CREATE INDEX idx_movies_release_date ON movies (release_date);
CREATE INDEX idx_movies_status       ON movies (status);
CREATE INDEX idx_movies_genres       ON movies USING gin(genres);

-- ─── theaters ────────────────────────────────────────────────────────────────

CREATE TABLE theaters (
    id         UUID         NOT NULL DEFAULT gen_random_uuid(),
    name       VARCHAR(150) NOT NULL,
    city       VARCHAR(100) NOT NULL,
    locality   VARCHAR(100) NOT NULL,
    address    TEXT,
    owner_id   UUID         NOT NULL,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ,

    CONSTRAINT pk_theaters PRIMARY KEY (id)
);

CREATE INDEX idx_theaters_city  ON theaters (lower(city));
CREATE INDEX idx_theaters_owner ON theaters (owner_id);

-- ─── screens ─────────────────────────────────────────────────────────────────

CREATE TABLE screens (
    id           UUID        NOT NULL DEFAULT gen_random_uuid(),
    theater_id   UUID        NOT NULL REFERENCES theaters(id) ON DELETE CASCADE,
    name         VARCHAR(50) NOT NULL,
    type         VARCHAR(20) NOT NULL DEFAULT 'STANDARD',
    total_seats  INT         NOT NULL CHECK (total_seats > 0),
    layout       JSONB       NOT NULL,
    active       BOOLEAN     NOT NULL DEFAULT TRUE,

    CONSTRAINT pk_screens     PRIMARY KEY (id),
    CONSTRAINT uq_screen_name UNIQUE (theater_id, name),
    CONSTRAINT chk_screen_type CHECK (type IN ('STANDARD','IMAX','DOLBY','FOUR_DX'))
);

CREATE INDEX idx_screens_theater ON screens (theater_id);

-- ─── shows ───────────────────────────────────────────────────────────────────

CREATE TABLE shows (
    id                UUID        NOT NULL DEFAULT gen_random_uuid(),
    movie_id          UUID        NOT NULL REFERENCES movies(id)  ON DELETE RESTRICT,
    screen_id         UUID        NOT NULL REFERENCES screens(id) ON DELETE RESTRICT,
    start_time        TIMESTAMP   NOT NULL,
    end_time          TIMESTAMP   NOT NULL,
    language          VARCHAR(30),
    subtitle_language VARCHAR(30),
    pricing           JSONB       NOT NULL,
    available_seats   INT         NOT NULL CHECK (available_seats >= 0),
    status            VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ,

    CONSTRAINT pk_shows     PRIMARY KEY (id),
    CONSTRAINT chk_show_status CHECK (
        status IN ('SCHEDULED','OPEN','HOUSEFULL','CANCELLED','COMPLETED')
    ),
    CONSTRAINT chk_show_times CHECK (end_time > start_time)
);

CREATE INDEX idx_shows_movie      ON shows (movie_id);
CREATE INDEX idx_shows_screen     ON shows (screen_id);
CREATE INDEX idx_shows_start_time ON shows (start_time);
CREATE INDEX idx_shows_status     ON shows (status);

-- Exclude overlapping shows on the same screen (PostgreSQL exclusion constraint)
-- Requires btree_gist extension
CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE shows ADD CONSTRAINT excl_no_screen_overlap
    EXCLUDE USING gist (
        screen_id WITH =,
        tsrange(start_time, end_time) WITH &&
    )
    WHERE (status NOT IN ('CANCELLED', 'COMPLETED'));

-- ─── Auto-update updated_at ───────────────────────────────────────────────────

CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN NEW.updated_at = now(); RETURN NEW; END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_movies_updated_at   BEFORE UPDATE ON movies   FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_theaters_updated_at BEFORE UPDATE ON theaters FOR EACH ROW EXECUTE FUNCTION set_updated_at();
CREATE TRIGGER trg_shows_updated_at    BEFORE UPDATE ON shows    FOR EACH ROW EXECUTE FUNCTION set_updated_at();
