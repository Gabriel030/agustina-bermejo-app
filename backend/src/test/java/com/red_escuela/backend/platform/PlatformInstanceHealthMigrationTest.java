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
class PlatformInstanceHealthMigrationTest {

    @Test
    void existingInstitutesKeepWorkingAndOneHealthRowFitsPerInstituteWithManyEvents() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("752")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            jdbc.update("insert into address default values");
            Long addressId = jdbc.queryForObject("select max(id) from address", Long.class);
            jdbc.update("insert into person (name, last_name, dni, email, username, address_id) values ('Seed', 'Person', '30111222', 'seed@example.com', 'seed.person', ?)", addressId);
            Long personId = jdbc.queryForObject("select max(id) from person", Long.class);
            jdbc.update("insert into platform_institute (name, web_address, created_at, created_by_id) values ('Instituto Norte', 'https://norte.example.org', now(), ?)", personId);
            Long instituteId = jdbc.queryForObject("select id from platform_institute", Long.class);

            Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target("753").load().migrate();

            jdbc.update("insert into platform_instance_health (institute_id, state, since, evaluated_at, reasons) values (?, 'OK', now(), now(), '[]'::jsonb)", instituteId);
            jdbc.update("insert into platform_instance_health_event (institute_id, from_state, to_state, at, reasons) values (?, null, 'OK', now(), '[]'::jsonb)", instituteId);
            jdbc.update("insert into platform_instance_health_event (institute_id, from_state, to_state, at, reasons) values (?, 'OK', 'OFFLINE', now(), '[\"Sin reporte hace 20 min\"]'::jsonb)", instituteId);
            assertThat(jdbc.queryForObject("select count(*) from platform_instance_health_event where institute_id = ?", Integer.class, instituteId)).isEqualTo(2);
            assertThatThrownBy(() -> jdbc.update("insert into platform_instance_health (institute_id, state, since, evaluated_at, reasons) values (?, 'OK', now(), now(), '[]'::jsonb)", instituteId))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }
}
