CREATE TABLE business_units (
    id         UUID         NOT NULL PRIMARY KEY,
    code       VARCHAR(20)  NOT NULL UNIQUE,
    name       VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

INSERT INTO business_units (id, code, name) VALUES
    ('00000000-0000-0000-0000-000000000001', 'SEMBAKO', 'Toko Sembako'),
    ('00000000-0000-0000-0000-000000000002', 'GALON',   'Air Galon'),
    ('00000000-0000-0000-0000-000000000003', 'LPG',     'LPG 3 kg');
