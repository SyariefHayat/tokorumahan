CREATE TABLE users (
    id                 BIGSERIAL    PRIMARY KEY,
    username           VARCHAR(50)  NOT NULL,
    full_name          VARCHAR(100) NOT NULL,
    role               VARCHAR(20)  NOT NULL CHECK (role IN ('owner', 'cashier')),
    pin_hash           TEXT         NOT NULL,
    is_active          BOOLEAN      NOT NULL DEFAULT TRUE,
    failed_login_count INTEGER      NOT NULL DEFAULT 0 CHECK (failed_login_count >= 0),
    locked_until       TIMESTAMPTZ,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_users_username_not_blank CHECK (btrim(username) <> ''),
    CONSTRAINT ck_users_full_name_not_blank CHECK (btrim(full_name) <> ''),
    CONSTRAINT ck_users_pin_hash_not_blank CHECK (btrim(pin_hash) <> '')
);

CREATE UNIQUE INDEX uq_users_username_lower ON users (LOWER(username));

CREATE TABLE owner_bootstrap_state (
    id            SMALLINT     PRIMARY KEY CHECK (id = 1),
    owner_user_id BIGINT       NOT NULL UNIQUE REFERENCES users (id),
    completed_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
