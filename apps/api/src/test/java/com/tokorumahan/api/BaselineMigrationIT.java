package com.tokorumahan.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class BaselineMigrationIT {

    @Autowired
    JdbcTemplate jdbc;

    @Test
    @Tag("REQ-F-PRD-007")
    void seedsThreeBusinessUnitsWithStableIds() {
        List<String> codes = jdbc.queryForList(
                "SELECT code FROM business_units ORDER BY code", String.class);

        assertThat(codes).containsExactly("GALON", "LPG", "SEMBAKO");
        assertThat(jdbc.queryForObject(
                "SELECT id::text FROM business_units WHERE code = 'SEMBAKO'", String.class))
                .isEqualTo("00000000-0000-0000-0000-000000000001");
        assertThat(jdbc.queryForObject(
                "SELECT id::text FROM business_units WHERE code = 'GALON'", String.class))
                .isEqualTo("00000000-0000-0000-0000-000000000002");
        assertThat(jdbc.queryForObject(
                "SELECT id::text FROM business_units WHERE code = 'LPG'", String.class))
                .isEqualTo("00000000-0000-0000-0000-000000000003");
    }

    @Test
    void createsModulithEventPublicationTable() {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM information_schema.tables "
                        + "WHERE table_schema = current_schema() "
                        + "AND table_name = 'event_publication'",
                Integer.class);

        assertThat(count).isEqualTo(1);
    }
}
