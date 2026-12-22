ALTER TABLE business_units
    ADD COLUMN is_active  BOOLEAN     NOT NULL DEFAULT TRUE,
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN updated_by BIGINT      REFERENCES users (id);

CREATE TABLE categories (
    id               BIGSERIAL    PRIMARY KEY,
    business_unit_id UUID         NOT NULL REFERENCES business_units (id),
    name             VARCHAR(100) NOT NULL,
    is_active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_by       BIGINT       NOT NULL REFERENCES users (id),
    updated_by       BIGINT       NOT NULL REFERENCES users (id),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_categories_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT uq_categories_unit_id UNIQUE (business_unit_id, id)
);

CREATE UNIQUE INDEX uq_categories_unit_name_lower
    ON categories (business_unit_id, LOWER(btrim(name)));

CREATE INDEX idx_categories_business_unit_id
    ON categories (business_unit_id);

CREATE TABLE audit_logs (
    id               BIGSERIAL    PRIMARY KEY,
    actor_user_id    BIGINT       NOT NULL REFERENCES users (id),
    business_unit_id UUID         REFERENCES business_units (id),
    action           VARCHAR(60)  NOT NULL,
    entity_type      VARCHAR(60)  NOT NULL,
    entity_id        VARCHAR(64)  NOT NULL,
    before_state     TEXT,
    after_state      TEXT,
    reason           TEXT,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_audit_logs_action_not_blank CHECK (btrim(action) <> ''),
    CONSTRAINT ck_audit_logs_entity_type_not_blank CHECK (btrim(entity_type) <> ''),
    CONSTRAINT ck_audit_logs_entity_id_not_blank CHECK (btrim(entity_id) <> '')
);

CREATE INDEX idx_audit_logs_entity ON audit_logs (entity_type, entity_id);
CREATE INDEX idx_audit_logs_business_unit_id ON audit_logs (business_unit_id);
CREATE INDEX idx_audit_logs_created_at ON audit_logs (created_at);
