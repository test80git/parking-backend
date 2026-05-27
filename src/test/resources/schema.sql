CREATE TABLE IF NOT EXISTS owners (
                                      id SERIAL PRIMARY KEY,
                                      full_name VARCHAR(200),
    phone VARCHAR(20),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN DEFAULT FALSE
    );

CREATE TABLE IF NOT EXISTS cars (
                                    id SERIAL PRIMARY KEY,
                                    plate_number VARCHAR(20) UNIQUE,
    brand VARCHAR(100),
    owner_id INT REFERENCES owners(id),
    is_deleted BOOLEAN DEFAULT FALSE
    );
