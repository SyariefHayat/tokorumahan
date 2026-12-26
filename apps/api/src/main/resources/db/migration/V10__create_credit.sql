-- V10: Skema modul Credit (CRD) — direktori pelanggan global, piutang bon terikat unit usaha,
-- penerimaan pembayaran piutang per unit, dan alokasi pembayaran append-only (CON-01..04, CON-06, CON-08, CON-14).

CREATE TABLE customers (
    id         BIGSERIAL    PRIMARY KEY,
    name       VARCHAR(120) NOT NULL,
    phone      VARCHAR(40),
    address    TEXT,
    note       TEXT,
    is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
    created_by BIGINT       NOT NULL REFERENCES users (id),
    updated_by BIGINT       NOT NULL REFERENCES users (id),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_customers_name_not_blank CHECK (btrim(name) <> '')
);

CREATE INDEX idx_customers_name_lower
    ON customers (LOWER(name));

CREATE TABLE receivables (
    id               BIGSERIAL   PRIMARY KEY,
    business_unit_id UUID        NOT NULL REFERENCES business_units (id),
    customer_id      BIGINT      NOT NULL REFERENCES customers (id),
    sale_id          BIGINT      NOT NULL UNIQUE REFERENCES sales (id),
    sale_number      VARCHAR(40) NOT NULL,
    original_amount  BIGINT      NOT NULL,
    paid_amount      BIGINT      NOT NULL DEFAULT 0,
    remaining_amount BIGINT      NOT NULL,
    status           VARCHAR(20) NOT NULL DEFAULT 'open',
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_receivables_original_positive CHECK (original_amount > 0),
    CONSTRAINT ck_receivables_paid_non_negative CHECK (paid_amount >= 0),
    CONSTRAINT ck_receivables_remaining_non_negative CHECK (remaining_amount >= 0),
    CONSTRAINT ck_receivables_status CHECK (status IN ('open', 'partial', 'paid', 'cancelled')),
    CONSTRAINT ck_receivables_balance_consistent CHECK (
        status = 'cancelled' OR remaining_amount = original_amount - paid_amount
    )
);

CREATE INDEX idx_receivables_customer_status_created
    ON receivables (customer_id, status, created_at ASC, id ASC);
CREATE INDEX idx_receivables_unit_status
    ON receivables (business_unit_id, status, created_at DESC, id DESC);

CREATE TABLE receivable_payments (
    id               BIGSERIAL   PRIMARY KEY,
    client_uuid      UUID        NOT NULL,
    request_hash     VARCHAR(64) NOT NULL,
    business_unit_id UUID        NOT NULL REFERENCES business_units (id),
    customer_id      BIGINT      NOT NULL REFERENCES customers (id),
    amount           BIGINT      NOT NULL,
    paid_at          TIMESTAMPTZ NOT NULL,
    received_by      BIGINT      NOT NULL REFERENCES users (id),
    note             TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_receivable_payments_amount_positive CHECK (amount > 0),
    CONSTRAINT uq_receivable_payments_client_unit UNIQUE (client_uuid, business_unit_id)
);

CREATE INDEX idx_receivable_payments_client_uuid
    ON receivable_payments (client_uuid, id ASC);
CREATE INDEX idx_receivable_payments_unit_paid_at
    ON receivable_payments (business_unit_id, paid_at DESC, id DESC);
CREATE INDEX idx_receivable_payments_customer
    ON receivable_payments (customer_id, paid_at DESC, id DESC);

CREATE TABLE receivable_payment_allocations (
    id               BIGSERIAL   PRIMARY KEY,
    payment_id       BIGINT      NOT NULL REFERENCES receivable_payments (id),
    receivable_id    BIGINT      NOT NULL REFERENCES receivables (id),
    business_unit_id UUID        NOT NULL REFERENCES business_units (id),
    amount           BIGINT      NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_receivable_payment_alloc_amount_positive CHECK (amount > 0)
);

CREATE INDEX idx_receivable_payment_allocations_payment
    ON receivable_payment_allocations (payment_id, id ASC);
CREATE INDEX idx_receivable_payment_allocations_receivable
    ON receivable_payment_allocations (receivable_id, id ASC);
