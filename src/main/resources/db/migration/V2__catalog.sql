-- Needed for the "no overlapping shows" exclusion constraint
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE cities (
                        id    BIGSERIAL PRIMARY KEY,
                        name  VARCHAR(100) NOT NULL,
                        state VARCHAR(100) NOT NULL
);
CREATE UNIQUE INDEX uq_cities_name ON cities (lower(name));

CREATE TABLE theatres (
                          id         BIGSERIAL PRIMARY KEY,
                          city_id    BIGINT       NOT NULL REFERENCES cities(id),
                          name       VARCHAR(150) NOT NULL,
                          address    VARCHAR(300) NOT NULL,
                          created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_theatres_city ON theatres(city_id);

CREATE TABLE screens (
                         id          BIGSERIAL PRIMARY KEY,
                         theatre_id  BIGINT      NOT NULL REFERENCES theatres(id),
                         name        VARCHAR(50) NOT NULL,
                         total_seats INT         NOT NULL,
                         UNIQUE (theatre_id, name)
);

CREATE TABLE seats (
                       id          BIGSERIAL PRIMARY KEY,
                       screen_id   BIGINT      NOT NULL REFERENCES screens(id) ON DELETE CASCADE,
                       row_label   VARCHAR(3)  NOT NULL,
                       seat_number INT         NOT NULL,
                       seat_type   VARCHAR(20) NOT NULL,
                       UNIQUE (screen_id, row_label, seat_number)
);

CREATE TABLE movies (
                        id               BIGSERIAL PRIMARY KEY,
                        title            VARCHAR(200)  NOT NULL,
                        description      VARCHAR(2000),
                        duration_minutes INT           NOT NULL,
                        language         VARCHAR(50)   NOT NULL,
                        genre            VARCHAR(100),
                        release_date     DATE,
                        poster_url       VARCHAR(500),
                        active           BOOLEAN       NOT NULL DEFAULT TRUE,
                        created_at       TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE TABLE shows (
                       id         BIGSERIAL PRIMARY KEY,
                       movie_id   BIGINT        NOT NULL REFERENCES movies(id),
                       screen_id  BIGINT        NOT NULL REFERENCES screens(id),
                       start_time TIMESTAMPTZ   NOT NULL,
                       end_time   TIMESTAMPTZ   NOT NULL,
                       base_price NUMERIC(10,2) NOT NULL,
                       created_at TIMESTAMPTZ   NOT NULL DEFAULT now(),
                       CHECK (end_time > start_time),
    -- Database-level guarantee: two shows on the same screen can never overlap
                       CONSTRAINT no_overlapping_shows
                           EXCLUDE USING gist (screen_id WITH =, tstzrange(start_time, end_time) WITH &&)
);
CREATE INDEX idx_shows_screen_start ON shows(screen_id, start_time);
CREATE INDEX idx_shows_movie_start  ON shows(movie_id, start_time);