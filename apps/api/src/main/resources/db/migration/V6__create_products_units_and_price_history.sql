CREATE TABLE products (
    id                    BIGSERIAL      PRIMARY KEY,
    business_unit_id      UUID           NOT NULL REFERENCES business_units (id),
    category_id           BIGINT,
    code                  VARCHAR(50),
    barcode               VARCHAR(64),
    name                  VARCHAR(150)   NOT NULL,
    base_unit             VARCHAR(50)    NOT NULL,
    min_stock             NUMERIC(12, 3) NOT NULL DEFAULT 0 CHECK (min_stock >= 0),
    current_cost_price    BIGINT         NOT NULL DEFAULT 0 CHECK (current_cost_price >= 0),
    current_selling_price BIGINT         NOT NULL CHECK (current_selling_price >= 0),
    is_active             BOOLEAN        NOT NULL DEFAULT TRUE,
    created_by            BIGINT         NOT NULL REFERENCES users (id),
    updated_by            BIGINT         NOT NULL REFERENCES users (id),
    created_at            TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT ck_products_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_products_base_unit_not_blank CHECK (btrim(base_unit) <> ''),
    CONSTRAINT fk_products_category_same_unit
        FOREIGN KEY (business_unit_id, category_id) REFERENCES categories (business_unit_id, id)
);

CREATE UNIQUE INDEX uq_products_unit_name_lower
    ON products (business_unit_id, LOWER(btrim(name)));

CREATE UNIQUE INDEX uq_products_unit_code_lower
    ON products (business_unit_id, LOWER(btrim(code)))
    WHERE code IS NOT NULL;

CREATE UNIQUE INDEX uq_products_unit_barcode_lower
    ON products (business_unit_id, LOWER(btrim(barcode)))
    WHERE barcode IS NOT NULL;

CREATE INDEX idx_products_business_unit_id ON products (business_unit_id);
CREATE INDEX idx_products_category_id ON products (category_id);

CREATE TABLE product_units (
    id             BIGSERIAL      PRIMARY KEY,
    product_id     BIGINT         NOT NULL REFERENCES products (id),
    unit_name      VARCHAR(50)    NOT NULL,
    factor_to_base NUMERIC(12, 3) NOT NULL CHECK (factor_to_base > 0),
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT ck_product_units_name_not_blank CHECK (btrim(unit_name) <> '')
);

CREATE UNIQUE INDEX uq_product_units_product_name_lower
    ON product_units (product_id, LOWER(btrim(unit_name)));

CREATE TABLE product_price_history (
    id                BIGSERIAL   PRIMARY KEY,
    product_id        BIGINT      NOT NULL REFERENCES products (id),
    old_cost_price    BIGINT      CHECK (old_cost_price IS NULL OR old_cost_price >= 0),
    new_cost_price    BIGINT      NOT NULL CHECK (new_cost_price >= 0),
    old_selling_price BIGINT      CHECK (old_selling_price IS NULL OR old_selling_price >= 0),
    new_selling_price BIGINT      NOT NULL CHECK (new_selling_price >= 0),
    changed_by        BIGINT      NOT NULL REFERENCES users (id),
    changed_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_product_price_history_product_id ON product_price_history (product_id, changed_at DESC);
