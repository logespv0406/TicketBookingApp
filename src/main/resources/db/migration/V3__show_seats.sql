CREATE TABLE show_seats (
                            id      BIGSERIAL PRIMARY KEY,
                            show_id BIGINT        NOT NULL REFERENCES shows(id) ON DELETE CASCADE,
                            seat_id BIGINT        NOT NULL REFERENCES seats(id),
                            status  VARCHAR(20)   NOT NULL DEFAULT 'AVAILABLE',
                            price   NUMERIC(10,2) NOT NULL,
                            version BIGINT        NOT NULL DEFAULT 0,
    -- A seat can exist only once per show: last line of defence against double booking
                            CONSTRAINT uq_show_seat UNIQUE (show_id, seat_id),
                            CONSTRAINT chk_show_seat_status CHECK (status IN ('AVAILABLE', 'LOCKED', 'BOOKED'))
);

CREATE INDEX idx_show_seats_show_status ON show_seats (show_id, status);

-- Backfill: shows you created last week get their seats too (premium = 1.5x base price)
INSERT INTO show_seats (show_id, seat_id, status, price)
SELECT sh.id,
       se.id,
       'AVAILABLE',
       CASE WHEN se.seat_type = 'PREMIUM' THEN ROUND(sh.base_price * 1.5, 2) ELSE sh.base_price END
FROM shows sh
         JOIN seats se ON se.screen_id = sh.screen_id;