USE atelier;
CREATE TABLE IF NOT EXISTS trade_demo_refund (
    order_id BIGINT PRIMARY KEY,
    request_key VARCHAR(107) NOT NULL,
    amount INT NOT NULL CHECK (amount > 0),
    created_at DATETIME(6) NOT NULL,
    FOREIGN KEY (order_id) REFERENCES trade_order(id)
) ENGINE=InnoDB;
