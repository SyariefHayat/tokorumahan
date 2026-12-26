package com.tokorumahan.api;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Helper pembersihan data operasional antar tes integrasi tanpa menghapus 3 seed tetap
 * pada {@code business_units} (karena {@code business_units.updated_by} merujuk ke {@code users.id},
 * {@code TRUNCATE TABLE users CASCADE} akan ikut mengosongkan {@code business_units}).
 */
public final class TestDatabaseCleaner {

    private TestDatabaseCleaner() {}

    public static void reset(JdbcTemplate jdbc) {
        jdbc.execute("""
                DO $$
                DECLARE
                    tbls text;
                BEGIN
                    SELECT string_agg(format('%I.%I', schemaname, tablename), ', ')
                    INTO tbls
                    FROM pg_tables
                    WHERE schemaname = 'public'
                      AND tablename NOT IN ('flyway_schema_history', 'event_publication', 'business_units', 'users');

                    IF tbls IS NOT NULL THEN
                        EXECUTE 'TRUNCATE TABLE ' || tbls || ' RESTART IDENTITY CASCADE';
                    END IF;
                END $$;
                """);
        jdbc.execute("UPDATE business_units SET updated_by = NULL");
        jdbc.execute("DELETE FROM users");
        jdbc.execute("""
                DO $$
                DECLARE
                    seq_name text;
                BEGIN
                    seq_name := pg_get_serial_sequence('public.users', 'id');
                    IF seq_name IS NOT NULL THEN
                        PERFORM setval(seq_name, 1, false);
                    END IF;
                END $$;
                """);
        jdbc.execute("""
                INSERT INTO business_units (id, code, name, is_active, updated_by) VALUES
                    ('00000000-0000-0000-0000-000000000001', 'SEMBAKO', 'Toko Sembako', TRUE, NULL),
                    ('00000000-0000-0000-0000-000000000002', 'GALON',   'Air Galon',    TRUE, NULL),
                    ('00000000-0000-0000-0000-000000000003', 'LPG',     'LPG 3 kg',     TRUE, NULL)
                ON CONFLICT (id) DO UPDATE
                SET name = EXCLUDED.name, is_active = TRUE, updated_by = NULL
                """);
    }
}
