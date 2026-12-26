-- V9: Skema modul Sales (SAL) — penjualan, item (append-only via revision), alokasi batch,
-- pembayaran tunai/bon, pembatalan beralasan, dan koreksi beralasan (CON-01..05, CON-08, CON-13, CON-14).

CREATE TABLE sales (
    id                   BIGSERIAL    PRIMARY KEY,
    sale_number          VARCHAR(40)  NOT NULL UNIQUE,
    client_uuid          UUID         NOT NULL UNIQUE,
    request_hash         VARCHAR(64)  NOT NULL,
    business_unit_id     UUID         NOT NULL REFERENCES business_units (id),
    cashier_id           BIGINT       NOT NULL REFERENCES users (id),
    cashier_name         VARCHAR(120) NOT NULL,
    customer_id          BIGINT,
    customer_name        VARCHAR(120),
    sold_at              TIMESTAMPTZ  NOT NULL,
    device_id            VARCHAR(120),
    total_amount         BIGINT       NOT NULL,
    status               VARCHAR(20)  NOT NULL DEFAULT 'completed',
    current_revision     INTEGER      NOT NULL DEFAULT 1,
    receivable_id        BIGINT,
    stock_review_flagged BOOLEAN      NOT NULL DEFAULT FALSE,
    note                 TEXT,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_sales_number_not_blank CHECK (btrim(sale_number) <> ''),
    CONSTRAINT ck_sales_total_non_negative CHECK (total_amount >= 0),
    CONSTRAINT ck_sales_status CHECK (status IN ('completed', 'cancelled')),
    CONSTRAINT ck_sales_revision_positive CHECK (current_revision >= 1)
);

CREATE INDEX idx_sales_unit_sold_at
    ON sales (business_unit_id, sold_at DESC, id DESC);
CREATE INDEX idx_sales_cashier_sold_at
    ON sales (cashier_id, sold_at DESC, id DESC);
CREATE INDEX idx_sales_customer
    ON sales (customer_id)
    WHERE customer_id IS NOT NULL;
CREATE INDEX idx_sales_status
    ON sales (status);

CREATE TABLE sale_items (
    id           BIGSERIAL      PRIMARY KEY,
    sale_id      BIGINT         NOT NULL REFERENCES sales (id),
    revision     INTEGER        NOT NULL DEFAULT 1,
    is_current   BOOLEAN        NOT NULL DEFAULT TRUE,
    product_id   BIGINT         NOT NULL REFERENCES products (id),
    product_name VARCHAR(150)   NOT NULL,
    quantity     NUMERIC(12, 3) NOT NULL,
    subtotal     BIGINT         NOT NULL,
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT ck_sale_items_qty_positive CHECK (quantity > 0),
    CONSTRAINT ck_sale_items_subtotal_non_negative CHECK (subtotal >= 0),
    CONSTRAINT ck_sale_items_revision_positive CHECK (revision >= 1)
);

CREATE INDEX idx_sale_items_sale_current
    ON sale_items (sale_id, is_current, id ASC);
CREATE INDEX idx_sale_items_product
    ON sale_items (product_id, sale_id);

CREATE TABLE sale_item_allocations (
    id           BIGSERIAL      PRIMARY KEY,
    sale_item_id BIGINT         NOT NULL REFERENCES sale_items (id),
    batch_id     BIGINT         NOT NULL REFERENCES inventory_batches (id),
    quantity     NUMERIC(12, 3) NOT NULL,
    unit_price   BIGINT         NOT NULL,
    line_total   BIGINT         NOT NULL,
    unit_cost    NUMERIC(14, 2) NOT NULL,
    is_deficit   BOOLEAN        NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT ck_sale_item_alloc_qty_positive CHECK (quantity > 0),
    CONSTRAINT ck_sale_item_alloc_unit_price_non_negative CHECK (unit_price >= 0),
    CONSTRAINT ck_sale_item_alloc_line_total_non_negative CHECK (line_total >= 0),
    CONSTRAINT ck_sale_item_alloc_unit_cost_non_negative CHECK (unit_cost >= 0)
);

CREATE INDEX idx_sale_item_allocations_item
    ON sale_item_allocations (sale_item_id, id ASC);
CREATE INDEX idx_sale_item_allocations_batch
    ON sale_item_allocations (batch_id);

CREATE TABLE sale_payments (
    id            BIGSERIAL   PRIMARY KEY,
    sale_id       BIGINT      NOT NULL UNIQUE REFERENCES sales (id),
    cash_amount   BIGINT      NOT NULL,
    cash_received BIGINT      NOT NULL,
    change_amount BIGINT      NOT NULL,
    bon_amount    BIGINT      NOT NULL,
    customer_id   BIGINT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_sale_payments_cash_non_negative CHECK (cash_amount >= 0),
    CONSTRAINT ck_sale_payments_received_non_negative CHECK (cash_received >= 0),
    CONSTRAINT ck_sale_payments_change_non_negative CHECK (change_amount >= 0),
    CONSTRAINT ck_sale_payments_bon_non_negative CHECK (bon_amount >= 0),
    CONSTRAINT ck_sale_payments_received_ge_cash CHECK (cash_received >= cash_amount),
    CONSTRAINT ck_sale_payments_change_exact CHECK (change_amount = cash_received - cash_amount),
    CONSTRAINT ck_sale_payments_bon_customer CHECK (bon_amount = 0 OR customer_id IS NOT NULL)
);

CREATE TABLE sale_cancellations (
    id           BIGSERIAL   PRIMARY KEY,
    sale_id      BIGINT      NOT NULL UNIQUE REFERENCES sales (id),
    reason       TEXT        NOT NULL,
    cancelled_by BIGINT      NOT NULL REFERENCES users (id),
    cancelled_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_sale_cancellations_reason_not_blank CHECK (btrim(reason) <> '')
);

CREATE TABLE sale_corrections (
    id           BIGSERIAL   PRIMARY KEY,
    sale_id      BIGINT      NOT NULL REFERENCES sales (id),
    reason       TEXT        NOT NULL,
    before_state TEXT        NOT NULL,
    after_state  TEXT        NOT NULL,
    corrected_by BIGINT      NOT NULL REFERENCES users (id),
    corrected_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_sale_corrections_reason_not_blank CHECK (btrim(reason) <> '')
);

CREATE INDEX idx_sale_corrections_sale
    ON sale_corrections (sale_id, id ASC);
