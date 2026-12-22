USE atelier;
CREATE TABLE IF NOT EXISTS dm_room (
 id BIGINT AUTO_INCREMENT PRIMARY KEY,
 creator BIGINT NOT NULL, low_id BIGINT NOT NULL, high_id BIGINT NOT NULL,
 post_id BIGINT NULL,
 scope_id BIGINT NOT NULL,
 low_read BIGINT NOT NULL DEFAULT 0, high_read BIGINT NOT NULL DEFAULT 0,
 UNIQUE(low_id,high_id,scope_id), INDEX(high_id),
 CHECK(low_id < high_id),
 FOREIGN KEY(low_id) REFERENCES member(id),
 FOREIGN KEY(high_id) REFERENCES member(id),
 FOREIGN KEY(post_id) REFERENCES market_listing(post_id) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS dm_message (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, room_id BIGINT NOT NULL,
 sender_id BIGINT NOT NULL, body VARCHAR(1000) NOT NULL,
 sent_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 INDEX(room_id,id), FOREIGN KEY(room_id) REFERENCES dm_room(id) ON DELETE CASCADE,
 FOREIGN KEY(sender_id) REFERENCES member(id)
);
CREATE TABLE IF NOT EXISTS market_deal (
 post_id BIGINT PRIMARY KEY, buyer_id BIGINT, amount INT, done BOOLEAN NOT NULL DEFAULT FALSE,
 dimensions VARCHAR(100), item_condition VARCHAR(100), delivery VARCHAR(100), place VARCHAR(200),
 FOREIGN KEY(post_id) REFERENCES market_listing(post_id) ON DELETE CASCADE,
 FOREIGN KEY(buyer_id) REFERENCES member(id)
);
CREATE TABLE IF NOT EXISTS market_offer (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, post_id BIGINT NOT NULL, bidder_id BIGINT NOT NULL,
 amount INT NOT NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 INDEX(post_id,id), FOREIGN KEY(post_id) REFERENCES market_listing(post_id) ON DELETE CASCADE,
 FOREIGN KEY(bidder_id) REFERENCES member(id)
);
