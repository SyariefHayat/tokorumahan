-- V7: Modul Inventory (INV) — batch persediaan, ledger stock_movements append-only,
-- penyesuaian stok/rusak/hilang, daftar kulakan manual, dan penanda konflik stok (CON-02..05, CON-12, CON-14).

CREATE TABLE inventory_batches (
    id               BIGSERIAL PRIMARY KEY,
    business_unit_id UUID           NOT NULL REFERENCES business_units (id),
    product_id       BIGINT         NOT NULL REFERENCES products (id),
    received_at      TIMESTAMPTZ    NOT NULL,
    initial_qty      NUMERIC(12, 3) NOT NULL CHECK (initial_qty >= 0),
    remaining_qty    NUMERIC(12, 3) NOT NULL,
    unit_cost        NUMERIC(14, 2) NOT NULL CHECK (unit_cost >= 0),
    selling_price    BIGINT         NOT NULL CHECK (selling_price >= 0),
    source_type      VARCHAR(30)    NOT NULL CHECK (source_type IN ('opening', 'purchase', 'adjustment', 'deficit')),
    source_id        BIGINT,
    is_deficit       BOOLEAN        NOT NULL DEFAULT FALSE,
    created_by       BIGINT         NOT NULL REFERENCES users (id),
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_inventory_batches_non_negative_normal CHECK (is_deficit = TRUE OR remaining_qty >= 0)
);

CREATE INDEX idx_inventory_batches_unit_product
    ON inventory_batches (business_unit_id, product_id, received_at, id);

CREATE INDEX idx_inventory_batches_product_remaining
    ON inventory_batches (product_id, remaining_qty);

CREATE TABLE stock_movements (
    id               BIGSERIAL PRIMARY KEY,
    business_unit_id UUID           NOT NULL REFERENCES business_units (id),
    product_id       BIGINT         NOT NULL REFERENCES products (id),
    batch_id         BIGINT         REFERENCES inventory_batches (id),
    movement_type    VARCHAR(30)    NOT NULL CHECK (movement_type IN ('opening', 'purchase', 'sale', 'sale_cancel', 'adjustment', 'damaged', 'lost')),
    quantity_change  NUMERIC(12, 3) NOT NULL CHECK (quantity_change <> 0),
    source_type      VARCHAR(30)    NOT NULL,
    source_id        BIGINT,
    occurred_at      TIMESTAMPTZ    NOT NULL,
    created_by       BIGINT         NOT NULL REFERENCES users (id),
    note             TEXT,
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_stock_movements_unit_occurred
    ON stock_movements (business_unit_id, occurred_at DESC, id DESC);

CREATE INDEX idx_stock_movements_product_occurred
    ON stock_movements (product_id, occurred_at DESC, id DESC);

CREATE TABLE stock_adjustments (
    id               BIGSERIAL PRIMARY KEY,
    business_unit_id UUID           NOT NULL REFERENCES business_units (id),
    product_id       BIGINT         NOT NULL REFERENCES products (id),
    batch_id         BIGINT         REFERENCES inventory_batches (id),
    adjustment_type  VARCHAR(20)    NOT NULL CHECK (adjustment_type IN ('correction', 'damaged', 'lost')),
    quantity_change  NUMERIC(12, 3) NOT NULL CHECK (quantity_change <> 0),
    unit_cost        NUMERIC(14, 2) CHECK (unit_cost IS NULL OR unit_cost >= 0),
    reason           TEXT           NOT NULL CHECK (char_length(trim(reason)) > 0),
    adjusted_by      BIGINT         NOT NULL REFERENCES users (id),
    adjusted_at      TIMESTAMPTZ    NOT NULL,
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_stock_adjustments_unit_adjusted
    ON stock_adjustments (business_unit_id, adjusted_at DESC, id DESC);

CREATE TABLE shopping_list_items (
    id               BIGSERIAL PRIMARY KEY,
    business_unit_id UUID           NOT NULL REFERENCES business_units (id),
    product_id       BIGINT         NOT NULL REFERENCES products (id),
    planned_qty      NUMERIC(12, 3) NOT NULL CHECK (planned_qty > 0),
    unit_label       VARCHAR(50),
    note             TEXT,
    status           VARCHAR(20)    NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'purchased', 'cancelled')),
    created_by       BIGINT         NOT NULL REFERENCES users (id),
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_by       BIGINT         NOT NULL REFERENCES users (id),
    updated_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_shopping_list_unit_status
    ON shopping_list_items (business_unit_id, status, id DESC);

CREATE TABLE stock_review_flags (
    id               BIGSERIAL PRIMARY KEY,
    business_unit_id UUID           NOT NULL REFERENCES business_units (id),
    product_id       BIGINT         NOT NULL REFERENCES products (id),
    sale_id          BIGINT,
    stock_after      NUMERIC(12, 3) NOT NULL,
    status           VARCHAR(20)    NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'resolved')),
    detected_at      TIMESTAMPTZ    NOT NULL,
    resolution_note  TEXT,
    resolved_by      BIGINT         REFERENCES users (id),
    resolved_at      TIMESTAMPTZ,
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_stock_review_flags_unit_status
    ON stock_review_flags (business_unit_id, status, detected_at DESC, id DESC);
