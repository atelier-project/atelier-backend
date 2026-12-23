USE atelier;

CREATE TABLE IF NOT EXISTS contest (
    id VARCHAR(64) PRIMARY KEY,
    label VARCHAR(100) NOT NULL,
    title VARCHAR(100) NOT NULL,
    description TEXT NOT NULL,
    cover VARCHAR(512) NOT NULL,
    starts_at DATETIME NOT NULL,
    ends_at DATETIME NOT NULL,
    CHECK (starts_at < ends_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS contest_entry (
    contest_id VARCHAR(64) NOT NULL,
    post_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (contest_id, post_id),
    FOREIGN KEY (contest_id) REFERENCES contest(id) ON DELETE CASCADE,
    FOREIGN KEY (post_id) REFERENCES general_post(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS studio (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    region VARCHAR(60) NOT NULL,
    description TEXT NOT NULL,
    image VARCHAR(512) NOT NULL,
    meeting VARCHAR(255) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS studio_detail_cover (
    studio_id VARCHAR(64) PRIMARY KEY,
    image VARCHAR(512) NOT NULL,
    FOREIGN KEY (studio_id) REFERENCES studio(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS studio_member (
    studio_id VARCHAR(64) NOT NULL,
    member_id BIGINT NOT NULL,
    joined_at DATETIME NOT NULL,
    PRIMARY KEY (studio_id, member_id),
    FOREIGN KEY (studio_id) REFERENCES studio(id) ON DELETE CASCADE,
    FOREIGN KEY (member_id) REFERENCES member(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS studio_message (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    studio_id VARCHAR(64) NOT NULL,
    member_id BIGINT NOT NULL,
    content VARCHAR(1000) NOT NULL,
    created_at DATETIME NOT NULL,
    INDEX (studio_id,id),
    FOREIGN KEY (studio_id) REFERENCES studio(id) ON DELETE CASCADE,
    FOREIGN KEY (member_id) REFERENCES member(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS studio_work (
    studio_id VARCHAR(64) NOT NULL,
    post_id BIGINT NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    PRIMARY KEY (studio_id,post_id),
    FOREIGN KEY (studio_id) REFERENCES studio(id) ON DELETE CASCADE,
    FOREIGN KEY (post_id) REFERENCES general_post(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS exhibition (
    id VARCHAR(64) PRIMARY KEY,
    kind VARCHAR(100) NOT NULL,
    title VARCHAR(100) NOT NULL,
    description TEXT NOT NULL,
    cover VARCHAR(512) NOT NULL,
    starts_on DATE NOT NULL,
    ends_on DATE NOT NULL,
    CHECK (starts_on <= ends_on)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS exhibition_work (
    exhibition_id VARCHAR(64) NOT NULL,
    post_id BIGINT NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    PRIMARY KEY (exhibition_id,post_id),
    FOREIGN KEY (exhibition_id) REFERENCES exhibition(id) ON DELETE CASCADE,
    FOREIGN KEY (post_id) REFERENCES general_post(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
