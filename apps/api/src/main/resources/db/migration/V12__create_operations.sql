-- V12: Skema modul Operasional Harian (OPS) — pembukaan, penutupan, hari tidak beroperasi,
-- rekonsiliasi kas fisik/selisih, dan riwayat koreksi append-only per unit usaha & tanggal WIB
-- (CON-01..04, CON-10, CON-12..14, REQ-F-OPS-001..012).

CREATE TABLE daily_operations (
    id                BIGSERIAL   PRIMARY KEY,
    business_unit_id  UUID        NOT NULL REFERENCES business_units (id),
    operation_date    DATE        NOT NULL,
    status            VARCHAR(20) NOT NULL,
    opening_balance   BIGINT      NOT NULL DEFAULT 0,
    expected_cash     BIGINT,
    physical_cash     BIGINT,
    cash_difference   BIGINT,
    difference_reason TEXT,
    note              TEXT,
    opened_by         BIGINT      NOT NULL REFERENCES users (id),
    opened_at         TIMESTAMPTZ NOT NULL,
    closed_by         BIGINT      REFERENCES users (id),
    closed_at         TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_daily_operations_unit_date UNIQUE (business_unit_id, operation_date),
    CONSTRAINT ck_daily_operations_status CHECK (status IN ('open', 'closed', 'non_operational')),
    CONSTRAINT ck_daily_operations_opening_nonneg CHECK (opening_balance >= 0),
    CONSTRAINT ck_daily_operations_physical_nonneg CHECK (physical_cash IS NULL OR physical_cash >= 0)
);

CREATE INDEX idx_daily_operations_unit_date
    ON daily_operations (business_unit_id, operation_date DESC, id DESC);
CREATE INDEX idx_daily_operations_date
    ON daily_operations (operation_date DESC, id DESC);

CREATE TABLE daily_operation_corrections (
    id                 BIGSERIAL   PRIMARY KEY,
    daily_operation_id BIGINT      NOT NULL REFERENCES daily_operations (id),
    reason             TEXT        NOT NULL,
    before_state       TEXT        NOT NULL,
    after_state        TEXT        NOT NULL,
    corrected_by       BIGINT      NOT NULL REFERENCES users (id),
    corrected_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_daily_operation_corrections_reason_not_blank CHECK (btrim(reason) <> '')
);

CREATE INDEX idx_daily_operation_corrections_op
    ON daily_operation_corrections (daily_operation_id, id ASC);
