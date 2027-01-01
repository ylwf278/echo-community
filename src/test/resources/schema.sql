CREATE TABLE app_user (
    id BIGINT PRIMARY KEY,
    nickname VARCHAR(64) NOT NULL,
    avatar VARCHAR(255),
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE post (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    author_id BIGINT NOT NULL,
    title VARCHAR(120) NOT NULL,
    content CLOB NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED',
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE TABLE post_stat (
    post_id BIGINT PRIMARY KEY,
    like_count INT NOT NULL DEFAULT 0,
    comment_count INT NOT NULL DEFAULT 0,
    view_count INT NOT NULL DEFAULT 0
);

CREATE TABLE comment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    content VARCHAR(1000) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED',
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE post_like (
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    PRIMARY KEY (post_id, user_id)
);

INSERT INTO app_user (id, nickname, avatar, status) VALUES (1, 'demo-user', NULL, 'ACTIVE');
