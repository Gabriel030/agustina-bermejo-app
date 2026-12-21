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
class PlatformInstituteEnvironmentMigrationTest {

    @Test
    void existingInstitutesBecomeProductionAndTheSameNameFitsOncePerEnvironment() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("630")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            jdbc.update("insert into address default values");
            Long addressId = jdbc.queryForObject("select max(id) from address", Long.class);
            jdbc.update("insert into person (name, last_name, dni, email, username, address_id) values ('Seed', 'Person', '30111222', 'seed@example.com', 'seed.person', ?)", addressId);
            Long personId = jdbc.queryForObject("select max(id) from person", Long.class);
            jdbc.update("insert into platform_institute (name, web_address, created_at, created_by_id) values ('Instituto Norte', 'https://norte.example.org', now(), ?)", personId);

            Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target("631").load().migrate();

            assertThat(jdbc.queryForObject("select environment from platform_institute where name = 'Instituto Norte'", String.class)).isEqualTo("PROD");
            assertThat(jdbc.queryForObject("select host_label from platform_institute where name = 'Instituto Norte'", String.class)).isNull();
            jdbc.update("insert into platform_institute (name, web_address, created_at, created_by_id, environment) values ('Instituto Norte', 'http://100.120.176.45:8081', now(), ?, 'DEV')", personId);
            assertThatThrownBy(() -> jdbc.update("insert into platform_institute (name, web_address, created_at, created_by_id, environment) values ('Instituto Norte', 'https://x.example.org', now(), ?, 'DEV')", personId))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update("insert into platform_institute (name, web_address, created_at, created_by_id, environment) values ('Instituto Sur', 'https://sur.example.org', now(), ?, 'QA')", personId))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }
}
