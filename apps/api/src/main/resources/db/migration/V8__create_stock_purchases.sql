-- V8: Modul Purchasing (PUR) — header pembelian/kulakan dan rincian item dengan referensi batch INV
-- serta client_uuid idempoten (CON-01, CON-02, CON-03, CON-06, CON-08, CON-14).

CREATE TABLE stock_purchases (
    id               BIGSERIAL PRIMARY KEY,
    business_unit_id UUID         NOT NULL REFERENCES business_units (id),
    client_uuid      UUID         UNIQUE,
    purchase_date    DATE         NOT NULL,
    total_cost       BIGINT       NOT NULL CHECK (total_cost >= 0),
    paid_from_cash   BOOLEAN      NOT NULL DEFAULT FALSE,
    payment_status   VARCHAR(20)  NOT NULL CHECK (payment_status IN ('unpaid', 'paid')),
    note             TEXT,
    created_by       BIGINT       NOT NULL REFERENCES users (id),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_stock_purchases_unit_date
    ON stock_purchases (business_unit_id, purchase_date DESC, id DESC);

CREATE TABLE stock_purchase_items (
    id                  BIGSERIAL PRIMARY KEY,
    purchase_id         BIGINT         NOT NULL REFERENCES stock_purchases (id) ON DELETE CASCADE,
    business_unit_id    UUID           NOT NULL REFERENCES business_units (id),
    product_id          BIGINT         NOT NULL REFERENCES products (id),
    product_name        VARCHAR(150)   NOT NULL,
    quantity_purchased  NUMERIC(12, 3) NOT NULL CHECK (quantity_purchased > 0),
    unit_name           VARCHAR(50)    NOT NULL,
    factor_to_base      NUMERIC(12, 3) NOT NULL CHECK (factor_to_base > 0),
    quantity_base       NUMERIC(12, 3) NOT NULL CHECK (quantity_base > 0),
    line_cost           BIGINT         NOT NULL CHECK (line_cost >= 0),
    unit_cost           NUMERIC(14, 2) NOT NULL CHECK (unit_cost >= 0),
    selling_price       BIGINT         NOT NULL CHECK (selling_price >= 0),
    inventory_batch_id  BIGINT         REFERENCES inventory_batches (id),
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_stock_purchase_items_purchase
    ON stock_purchase_items (purchase_id, id);

CREATE INDEX idx_stock_purchase_items_product
    ON stock_purchase_items (product_id, id DESC);
