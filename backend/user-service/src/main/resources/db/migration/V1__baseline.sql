-- Baseline: matches the User and Follow entities.
-- users.id is the auth-service user id, so it has no sequence of its own.
CREATE TABLE users (
    id                  BIGINT       PRIMARY KEY,
    username            VARCHAR(50)  NOT NULL,
    email               VARCHAR(255) NOT NULL,
    full_name           VARCHAR(100),
    bio                 VARCHAR(500),
    profile_picture_url VARCHAR(255),
    created_at          TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email)
);

-- One row per "follower follows followee"; the composite key blocks duplicates.
CREATE TABLE follows (
    follower_id BIGINT       NOT NULL,
    followee_id BIGINT       NOT NULL,
    created_at  TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_follows PRIMARY KEY (follower_id, followee_id),
    CONSTRAINT fk_follows_follower FOREIGN KEY (follower_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_follows_followee FOREIGN KEY (followee_id) REFERENCES users (id) ON DELETE CASCADE
);

-- "Who follows X": the primary key already covers "whom does X follow".
CREATE INDEX idx_follows_followee ON follows (followee_id, follower_id);
