package com.red_escuela.backend.platform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@Tag("migration")
class PlatformInstanceSampleMigrationTest {

    @Test
    void existingInstitutesGetAnEmptyReportIntervalAndASampleCanBeStoredOncePerInstant() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("631")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            jdbc.update("insert into address default values");
            Long addressId = jdbc.queryForObject("select max(id) from address", Long.class);
            jdbc.update("insert into person (name, last_name, dni, email, username, address_id) values ('Seed', 'Person', '30111222', 'seed@example.com', 'seed.person', ?)", addressId);
            Long personId = jdbc.queryForObject("select max(id) from person", Long.class);
            jdbc.update("insert into platform_institute (name, web_address, created_at, created_by_id) values ('Instituto Norte', 'https://norte.example.org', now(), ?)", personId);
            Long instituteId = jdbc.queryForObject("select id from platform_institute", Long.class);

            Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target("632").load().migrate();

            assertThat(jdbc.queryForObject("select report_interval_seconds from platform_institute where id = ?", Integer.class, instituteId)).isNull();
            jdbc.update("insert into platform_instance_sample (institute_id, sampled_at, window_seconds, top_routes) values (?, '2026-12-21 10:00:00', 60, '[]'::jsonb)", instituteId);
            jdbc.update("insert into platform_instance_sample (institute_id, sampled_at, window_seconds) values (?, '2026-12-21 10:01:00', 60)", instituteId);
            assertThat(jdbc.queryForObject("select partial from platform_instance_sample where sampled_at = '2026-12-21 10:00:00'", Boolean.class)).isFalse();
            assertThatThrownBy(() -> jdbc.update("insert into platform_instance_sample (institute_id, sampled_at, window_seconds) values (?, '2026-12-21 10:00:00', 60)", instituteId))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }
}
