-- DB 생성
CREATE DATABASE IF NOT EXISTS atelier
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE atelier;

-- 회원
CREATE TABLE member (
                        id                 BIGINT        AUTO_INCREMENT PRIMARY KEY,
                        nickname           VARCHAR(26)   NOT NULL UNIQUE,
                        email              VARCHAR(254)  NOT NULL UNIQUE,
                        phone              VARCHAR(20)   NOT NULL UNIQUE,
                        password           VARCHAR(255)  NOT NULL,
                        name               VARCHAR(50)   NOT NULL,
                        birth_date         DATE          NOT NULL,
                        profile_image_path VARCHAR(255),
                        role               VARCHAR(20)   NOT NULL DEFAULT 'USER',
                        login_fail_count   INT           NOT NULL DEFAULT 0,
                        locked_until       DATETIME,
                        created_at         DATETIME      NOT NULL,
                        updated_at         DATETIME      NOT NULL,
                        deleted_at         DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 공지사항
CREATE TABLE notice (
                        id         BIGINT        AUTO_INCREMENT PRIMARY KEY,
                        member_id  BIGINT        NOT NULL,
                        title      VARCHAR(100)  NOT NULL,
                        content    TEXT          NOT NULL,
                        pin_order  INT           UNIQUE,
                        view_count INT           NOT NULL DEFAULT 0,
                        created_at DATETIME      NOT NULL,
                        updated_at DATETIME      NOT NULL,
                        deleted_at DATETIME,
                        CHECK (pin_order BETWEEN 1 AND 3),
                        FOREIGN KEY (member_id) REFERENCES member (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- FAQ
CREATE TABLE faq (
                     id         BIGINT        AUTO_INCREMENT PRIMARY KEY,
                     member_id  BIGINT        NOT NULL,
                     title      VARCHAR(100)  NOT NULL,
                     content    VARCHAR(1000) NOT NULL,
                     created_at DATETIME      NOT NULL,
                     updated_at DATETIME      NOT NULL,
                     deleted_at DATETIME,
                     FOREIGN KEY (member_id) REFERENCES member (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 일반 게시물
CREATE TABLE general_post (
                              id         BIGINT        AUTO_INCREMENT PRIMARY KEY,
                              member_id  BIGINT        NOT NULL,
                              title      VARCHAR(100)  NOT NULL,
                              content    VARCHAR(2000),
                              view_count INT           NOT NULL DEFAULT 0,
                              created_at DATETIME      NOT NULL,
                              updated_at DATETIME      NOT NULL,
                              deleted_at DATETIME,
                              FOREIGN KEY (member_id) REFERENCES member (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 댓글
CREATE TABLE comment (
                         id              BIGINT        AUTO_INCREMENT PRIMARY KEY,
                         general_post_id BIGINT        NOT NULL,
                         member_id       BIGINT        NOT NULL,
                         content         VARCHAR(1000) NOT NULL,
                         created_at      DATETIME      NOT NULL,
                         updated_at      DATETIME      NOT NULL,
                         deleted_at      DATETIME,
                         FOREIGN KEY (general_post_id) REFERENCES general_post (id) ON DELETE CASCADE,
                         FOREIGN KEY (member_id) REFERENCES member (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 게시물 좋아요
CREATE TABLE general_post_like (
                                   id              BIGINT   AUTO_INCREMENT PRIMARY KEY,
                                   general_post_id BIGINT   NOT NULL,
                                   member_id       BIGINT   NOT NULL,
                                   created_at      DATETIME NOT NULL,
                                   updated_at      DATETIME NOT NULL,
                                   UNIQUE (member_id, general_post_id),
                                   FOREIGN KEY (general_post_id) REFERENCES general_post (id) ON DELETE CASCADE,
                                   FOREIGN KEY (member_id) REFERENCES member (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 댓글 좋아요
CREATE TABLE comment_like (
                              id         BIGINT   AUTO_INCREMENT PRIMARY KEY,
                              comment_id BIGINT   NOT NULL,
                              member_id  BIGINT   NOT NULL,
                              created_at DATETIME NOT NULL,
                              updated_at DATETIME NOT NULL,
                              UNIQUE (member_id, comment_id),
                              FOREIGN KEY (comment_id) REFERENCES comment (id) ON DELETE CASCADE,
                              FOREIGN KEY (member_id) REFERENCES member (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 업로드 파일(공지 사진 · 첨부파일, 게시물 사진)
CREATE TABLE upload_file (
                             id            BIGINT        AUTO_INCREMENT PRIMARY KEY,
                             member_id     BIGINT        NOT NULL,
                             target_type   VARCHAR(30)   NOT NULL,
                             target_id     BIGINT,
                             original_name VARCHAR(255)  NOT NULL,
                             stored_path   VARCHAR(255)  NOT NULL UNIQUE,
                             content_type  VARCHAR(100)  NOT NULL,
                             file_size     BIGINT        NOT NULL,
                             sort_order    INT,
                             created_at    DATETIME      NOT NULL,
                             updated_at    DATETIME      NOT NULL,
                             INDEX (target_type, target_id),
                             FOREIGN KEY (member_id) REFERENCES member (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;