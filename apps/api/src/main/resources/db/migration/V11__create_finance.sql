-- V11: Skema modul Finance (FIN) — ledger kas append-only per unit usaha, pengeluaran operasional,
-- penarikan rumah tangga Pemilik, dan transfer kas antarunit (CON-01..04, CON-06, CON-08, CON-13, CON-14).

CREATE TABLE cash_transactions (
    id               BIGSERIAL   PRIMARY KEY,
    business_unit_id UUID        NOT NULL REFERENCES business_units (id),
    txn_type         VARCHAR(30) NOT NULL,
    amount           BIGINT      NOT NULL,
    operation_date   DATE        NOT NULL,
    occurred_at      TIMESTAMPTZ NOT NULL,
    source_type      VARCHAR(40),
    source_id        BIGINT,
    created_by       BIGINT      NOT NULL REFERENCES users (id),
    note             TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_cash_transactions_type CHECK (txn_type IN (
        'opening_balance',
        'sale_cash',
        'sale_refund',
        'sale_correction',
        'receivable_payment',
        'stock_purchase',
        'expense',
        'owner_withdrawal',
        'transfer_in',
        'transfer_out',
        'cash_difference'
    )),
    CONSTRAINT ck_cash_transactions_amount_nonzero CHECK (amount <> 0)
);

CREATE INDEX idx_cash_transactions_unit_date
    ON cash_transactions (business_unit_id, operation_date DESC, occurred_at DESC, id DESC);
CREATE INDEX idx_cash_transactions_type_date
    ON cash_transactions (txn_type, operation_date DESC, id DESC);
CREATE INDEX idx_cash_transactions_source
    ON cash_transactions (source_type, source_id)
    WHERE source_id IS NOT NULL;

CREATE TABLE expenses (
    id               BIGSERIAL   PRIMARY KEY,
    client_uuid      UUID        NOT NULL UNIQUE,
    request_hash     VARCHAR(64) NOT NULL,
    business_unit_id UUID        NOT NULL REFERENCES business_units (id),
    amount           BIGINT      NOT NULL,
    expense_date     DATE        NOT NULL,
    description      TEXT        NOT NULL,
    recorded_by      BIGINT      NOT NULL REFERENCES users (id),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_expenses_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_expenses_description_not_blank CHECK (btrim(description) <> '')
);

CREATE INDEX idx_expenses_unit_date
    ON expenses (business_unit_id, expense_date DESC, id DESC);
CREATE INDEX idx_expenses_recorded_by
    ON expenses (recorded_by, expense_date DESC, id DESC);

CREATE TABLE owner_withdrawals (
    id               BIGSERIAL   PRIMARY KEY,
    client_uuid      UUID        NOT NULL UNIQUE,
    request_hash     VARCHAR(64) NOT NULL,
    business_unit_id UUID        NOT NULL REFERENCES business_units (id),
    amount           BIGINT      NOT NULL,
    withdrawal_date  DATE        NOT NULL,
    note             TEXT,
    recorded_by      BIGINT      NOT NULL REFERENCES users (id),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_owner_withdrawals_amount_positive CHECK (amount > 0)
);

CREATE INDEX idx_owner_withdrawals_unit_date
    ON owner_withdrawals (business_unit_id, withdrawal_date DESC, id DESC);

CREATE TABLE cash_transfers (
    id                    BIGSERIAL   PRIMARY KEY,
    client_uuid           UUID        UNIQUE,
    request_hash          VARCHAR(64),
    from_business_unit_id UUID        NOT NULL REFERENCES business_units (id),
    to_business_unit_id   UUID        NOT NULL REFERENCES business_units (id),
    amount                BIGINT      NOT NULL,
    transfer_date         DATE        NOT NULL,
    note                  TEXT,
    recorded_by           BIGINT      NOT NULL REFERENCES users (id),
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_cash_transfers_amount_positive CHECK (amount > 0),
    CONSTRAINT ck_cash_transfers_distinct_units CHECK (from_business_unit_id <> to_business_unit_id)
);

CREATE INDEX idx_cash_transfers_date
    ON cash_transfers (transfer_date DESC, id DESC);
