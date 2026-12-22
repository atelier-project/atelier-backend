USE atelier;

CREATE TABLE IF NOT EXISTS market_listing (
    post_id BIGINT PRIMARY KEY,
    kind VARCHAR(12) NOT NULL,
    price INT NOT NULL,
    buy_now INT NULL,
    ends_at DATETIME NULL,
    CHECK (kind IN ('sale', 'auction')),
    CHECK (price > 0),
    CHECK (buy_now IS NULL OR buy_now > price),
    CHECK ((kind = 'auction' AND ends_at IS NOT NULL)
        OR (kind = 'sale' AND ends_at IS NULL AND buy_now IS NULL)),
    FOREIGN KEY (post_id) REFERENCES general_post(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
