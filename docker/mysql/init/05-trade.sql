USE atelier;
CREATE TABLE IF NOT EXISTS trade_listing (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 seller_id BIGINT NOT NULL,
 kind VARCHAR(10) NOT NULL,
 status VARCHAR(20) NOT NULL,
 title VARCHAR(100) NOT NULL,
 description VARCHAR(2000) NOT NULL,
 price INT NOT NULL,
 minimum_step INT NOT NULL,
 buy_now INT NULL,
 starts_at DATETIME(6) NULL,
 ends_at DATETIME(6) NULL,
 highest_bid_id BIGINT NULL,
 highest_amount INT NULL,
 active_order_id BIGINT NULL,
 created_at DATETIME(6) NOT NULL,
 updated_at DATETIME(6) NOT NULL,
 INDEX trade_due (status, ends_at, id),
 FOREIGN KEY (seller_id) REFERENCES member(id),
 CHECK (kind IN ('SALE','AUCTION')),
 CHECK (status IN ('AVAILABLE','SCHEDULED','ACTIVE','RESERVED','SOLD','AWARDED','COMPLETED','UNSOLD','DEFAULTED','CANCELLED')),
 CHECK (price BETWEEN 1000 AND 1000000000 AND minimum_step BETWEEN 1 AND 1000000000),
 CHECK (buy_now IS NULL OR (buy_now > price AND buy_now <= 1000000000)),
 CHECK ((kind='SALE' AND starts_at IS NULL AND ends_at IS NULL AND buy_now IS NULL)
     OR (kind='AUCTION' AND starts_at IS NOT NULL AND ends_at IS NOT NULL AND starts_at<ends_at))
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS trade_bid (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 listing_id BIGINT NOT NULL,
 bidder_id BIGINT NOT NULL,
 amount INT NOT NULL CHECK (amount BETWEEN 1000 AND 1000000000),
 request_key VARCHAR(100) NOT NULL,
 created_at DATETIME(6) NOT NULL,
 UNIQUE (listing_id,bidder_id,request_key),
 INDEX (listing_id,id),
 FOREIGN KEY (listing_id) REFERENCES trade_listing(id),
 FOREIGN KEY (bidder_id) REFERENCES member(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS trade_order (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 listing_id BIGINT NOT NULL,
 buyer_id BIGINT NOT NULL,
 source VARCHAR(12) NOT NULL,
 status VARCHAR(16) NOT NULL,
 amount INT NOT NULL CHECK (amount BETWEEN 1000 AND 1000000000),
 due_at DATETIME(6) NOT NULL,
 created_at DATETIME(6) NOT NULL,
 request_key VARCHAR(100) NOT NULL,
 award_listing_id BIGINT GENERATED ALWAYS AS (CASE WHEN source='AWARD' THEN listing_id END) STORED,
 UNIQUE (listing_id,buyer_id,request_key),
 UNIQUE (award_listing_id),
 INDEX (status,due_at,id),
 FOREIGN KEY (listing_id) REFERENCES trade_listing(id),
 FOREIGN KEY (buyer_id) REFERENCES member(id),
 CHECK (source IN ('SALE','BUY_NOW','AWARD')),
 CHECK (status IN ('PENDING','PAID','FAILED','EXPIRED','REFUNDED'))
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS trade_demo_payment (
 order_id BIGINT PRIMARY KEY,
 request_key VARCHAR(100) NOT NULL,
 outcome VARCHAR(10) NOT NULL,
 amount INT NOT NULL,
 created_at DATETIME(6) NOT NULL,
 CHECK (outcome IN ('APPROVED','FAILED')),
 FOREIGN KEY (order_id) REFERENCES trade_order(id)
) ENGINE=InnoDB;
