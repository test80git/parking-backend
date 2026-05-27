-- init.sql
CREATE TABLE IF NOT EXISTS parking_lots
(
    id            SERIAL PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    rows_count    INT            DEFAULT 4,
    cols_count    INT            DEFAULT 5,
    price_per_day DECIMAL(10, 2) DEFAULT 100.00,
    created_at    TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    is_deleted    BOOLEAN        DEFAULT FALSE,
    is_current    BOOLEAN        DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS spots
(
    id           SERIAL PRIMARY KEY,
    lot_id       INT REFERENCES parking_lots (id),
    spot_number  VARCHAR(10) NOT NULL,
    status       VARCHAR(20) DEFAULT 'free',
    booked_until TIMESTAMP,
    is_deleted   BOOLEAN     DEFAULT FALSE,
    UNIQUE (lot_id, spot_number)
);

CREATE TABLE IF NOT EXISTS owners
(
    id         SERIAL PRIMARY KEY,
    full_name  VARCHAR(200) NOT NULL,
    phone      VARCHAR(20) UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN   DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS cars
(
    id           SERIAL PRIMARY KEY,
    plate_number VARCHAR(20) UNIQUE NOT NULL,
    brand        VARCHAR(100),
    owner_id     INT REFERENCES owners (id),
    is_deleted   BOOLEAN DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS parking_sessions
(
    id          SERIAL PRIMARY KEY,
    spot_id     INT REFERENCES spots (id),
    car_id      INT REFERENCES cars (id),
    start_time  TIMESTAMP NOT NULL,
    end_time    TIMESTAMP NOT NULL,
    total_price DECIMAL(10, 2) DEFAULT 0,
    status      VARCHAR(20)    DEFAULT 'occupied',
    is_paid     BOOLEAN        DEFAULT FALSE,
    is_deleted  BOOLEAN        DEFAULT FALSE,
    created_at  TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP      DEFAULT CURRENT_TIMESTAMP
);

-- Создаём тестовую стоянку
INSERT INTO parking_lots (name, rows_count, cols_count)
VALUES ('Тестовая стоянка', 4, 5)
ON CONFLICT DO NOTHING;

-- Создаём места (A1-A5, B1-B5, C1-C5, D1-D5)
DO
$$
    DECLARE
        lot_id_var INT;
        rows_text  CHAR(1)[] := ARRAY ['A', 'B', 'C', 'D'];
        row_text   CHAR(1);
        col_num    INT;
    BEGIN
        SELECT id INTO lot_id_var FROM parking_lots WHERE name = 'Тестовая стоянка' LIMIT 1;

        FOREACH row_text IN ARRAY rows_text
            LOOP
                FOR col_num IN 1..5
                    LOOP
                        INSERT INTO spots (lot_id, spot_number, status)
                        VALUES (lot_id_var, row_text || col_num, 'free')
                        ON CONFLICT DO NOTHING;
                    END LOOP;
            END LOOP;
    END
$$;
