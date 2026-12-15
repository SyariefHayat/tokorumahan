CREATE TABLE user_sessions (
    id               BIGSERIAL    PRIMARY KEY,
    user_id          BIGINT       NOT NULL REFERENCES users (id),
    token_hash       VARCHAR(64)  NOT NULL UNIQUE,
    device_id        VARCHAR(100) NOT NULL,
    device_label     VARCHAR(100),
    last_activity_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expires_at       TIMESTAMPTZ  NOT NULL,
    revoked_at       TIMESTAMPTZ,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_user_sessions_device_id_not_blank CHECK (btrim(device_id) <> ''),
    CONSTRAINT ck_user_sessions_token_hash_not_blank CHECK (btrim(token_hash) <> '')
);

CREATE INDEX idx_user_sessions_user_id ON user_sessions (user_id);
