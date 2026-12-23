-- =====================================================================
-- V1: BookLog 초기 스키마
-- 2026-12 기준 최종 구조. 이후 변경은 V2, V3 ... 새 파일로만 추가한다.
-- (이미 적용된 이 파일은 고치지 않는다. 고치면 체크섬이 달라져 서버가 시작되지 않는다.)
-- =====================================================================

-- ---------------------------------------------------------------------
-- 회원
-- ---------------------------------------------------------------------
CREATE TABLE member
(
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    login_id    VARCHAR(50)  NULL COMMENT '아이디 회원만. 네이버 회원은 NULL',
    password    VARCHAR(255) NULL COMMENT '아이디 회원만. 네이버 회원은 NULL',
    nickname    VARCHAR(30)  NOT NULL,
    provider    VARCHAR(20)  NOT NULL COMMENT 'LOCAL, NAVER',
    provider_id VARCHAR(100) NULL COMMENT '네이버 회원 고유 id',
    created_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_member_login_id UNIQUE (login_id),
    CONSTRAINT uk_member_provider UNIQUE (provider, provider_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE refresh_token
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    member_id  BIGINT      NOT NULL,
    token_hash VARCHAR(64) NOT NULL COMMENT 'SHA-256 해시. 원문은 저장하지 않는다',
    expires_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_refresh_token_hash UNIQUE (token_hash)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 책, 서재
-- ---------------------------------------------------------------------
CREATE TABLE book
(
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    isbn           VARCHAR(13)  NOT NULL,
    title          VARCHAR(255) NOT NULL,
    authors        VARCHAR(255) NULL,
    publisher      VARCHAR(255) NULL,
    thumbnail_url  VARCHAR(255) NULL,
    published_date DATE         NULL,
    created_at     DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_book_isbn UNIQUE (isbn)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE shelf_item
(
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    member_id   BIGINT      NOT NULL,
    book_id     BIGINT      NOT NULL,
    status      VARCHAR(20) NOT NULL COMMENT 'WANT_TO_READ, READING, FINISHED',
    started_at  DATE        NULL,
    finished_at DATE        NULL,
    created_at  DATETIME(6) NOT NULL,
    updated_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_shelf_member_book UNIQUE (member_id, book_id),
    INDEX idx_shelf_book (book_id),
    CONSTRAINT fk_shelf_book FOREIGN KEY (book_id) REFERENCES book (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 기록, 좋아요
-- ---------------------------------------------------------------------
CREATE TABLE reading_record
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    member_id  BIGINT      NOT NULL,
    book_id    BIGINT      NOT NULL,
    content    TEXT        NOT NULL,
    rating     INT         NULL COMMENT 'NULL이면 일반 기록, 값이 있으면 리뷰',
    visibility VARCHAR(10) NOT NULL COMMENT 'PUBLIC, PRIVATE',
    like_count INT         NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_record_member (member_id),
    INDEX idx_record_book_visibility_created (book_id, visibility, created_at),
    INDEX idx_record_book_visibility_likes (book_id, visibility, like_count, created_at),
    CONSTRAINT fk_record_member FOREIGN KEY (member_id) REFERENCES member (id),
    CONSTRAINT fk_record_book FOREIGN KEY (book_id) REFERENCES book (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE record_like
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    record_id  BIGINT      NOT NULL,
    member_id  BIGINT      NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_record_like_record_member UNIQUE (record_id, member_id),
    INDEX idx_record_like_member (member_id),
    CONSTRAINT fk_record_like_record FOREIGN KEY (record_id) REFERENCES reading_record (id),
    CONSTRAINT fk_record_like_member FOREIGN KEY (member_id) REFERENCES member (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 독서모임, 참가 신청
-- ---------------------------------------------------------------------
CREATE TABLE reading_group
(
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    leader_id     BIGINT        NOT NULL,
    book_id       BIGINT        NOT NULL,
    title         VARCHAR(100)  NOT NULL,
    description   VARCHAR(1000) NULL,
    capacity      INT           NOT NULL,
    current_count INT           NOT NULL,
    status        VARCHAR(20)   NOT NULL COMMENT 'RECRUITING, CLOSED',
    created_at    DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_group_leader (leader_id),
    INDEX idx_group_book (book_id),
    INDEX idx_group_status_created (status, created_at),
    CONSTRAINT fk_group_leader FOREIGN KEY (leader_id) REFERENCES member (id),
    CONSTRAINT fk_group_book FOREIGN KEY (book_id) REFERENCES book (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE group_application
(
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    group_id     BIGINT      NOT NULL,
    member_id    BIGINT      NOT NULL,
    status       VARCHAR(20) NOT NULL COMMENT 'PENDING, APPROVED, REJECTED, LEFT, KICKED',
    requested_at DATETIME(6) NOT NULL,
    decided_at   DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_application_group_member UNIQUE (group_id, member_id),
    INDEX idx_application_member (member_id),
    CONSTRAINT fk_application_group FOREIGN KEY (group_id) REFERENCES reading_group (id),
    CONSTRAINT fk_application_member FOREIGN KEY (member_id) REFERENCES member (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- 모임 게시판
-- ---------------------------------------------------------------------
CREATE TABLE group_post
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    group_id   BIGINT       NOT NULL,
    author_id  BIGINT       NOT NULL,
    category   VARCHAR(20)  NOT NULL COMMENT 'NOTICE, INTRO, DISCUSSION, FREE',
    title      VARCHAR(100) NOT NULL,
    content    TEXT         NOT NULL,
    pinned     BIT(1)       NOT NULL COMMENT '공지만 고정 가능',
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_post_group_pinned_created (group_id, pinned, created_at),
    INDEX idx_post_author (author_id),
    CONSTRAINT fk_post_group FOREIGN KEY (group_id) REFERENCES reading_group (id),
    CONSTRAINT fk_post_author FOREIGN KEY (author_id) REFERENCES member (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE post_comment
(
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    post_id    BIGINT        NOT NULL,
    author_id  BIGINT        NOT NULL,
    content    VARCHAR(1000) NOT NULL,
    created_at DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_comment_post (post_id),
    INDEX idx_comment_author (author_id),
    CONSTRAINT fk_comment_post FOREIGN KEY (post_id) REFERENCES group_post (id),
    CONSTRAINT fk_comment_author FOREIGN KEY (author_id) REFERENCES member (id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci;