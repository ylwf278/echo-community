CREATE TABLE IF NOT EXISTS app_user (
    id BIGINT PRIMARY KEY,
    nickname VARCHAR(64) NOT NULL,
    avatar VARCHAR(255),
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE IF NOT EXISTS post (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    author_id BIGINT NOT NULL,
    title VARCHAR(120) NOT NULL,
    content TEXT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    INDEX idx_post_created (created_at DESC, id DESC),
    INDEX idx_post_author (author_id, created_at DESC)
);

CREATE TABLE IF NOT EXISTS post_stat (
    post_id BIGINT PRIMARY KEY,
    like_count INT NOT NULL DEFAULT 0,
    comment_count INT NOT NULL DEFAULT 0,
    view_count INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_stat_post FOREIGN KEY (post_id) REFERENCES post (id)
);

CREATE TABLE IF NOT EXISTS comment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    content VARCHAR(1000) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED',
    created_at DATETIME(6) NOT NULL,
    INDEX idx_comment_post (post_id, created_at, id),
    CONSTRAINT fk_comment_post FOREIGN KEY (post_id) REFERENCES post (id)
);

CREATE TABLE IF NOT EXISTS post_like (
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (post_id, user_id),
    CONSTRAINT fk_like_post FOREIGN KEY (post_id) REFERENCES post (id)
);

INSERT IGNORE INTO app_user (id, nickname, avatar, status)
VALUES (1, 'demo-user', NULL, 'ACTIVE');
