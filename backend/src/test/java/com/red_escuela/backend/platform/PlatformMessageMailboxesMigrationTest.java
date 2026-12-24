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
class PlatformMessageMailboxesMigrationTest {

    private static final String MESSAGE_ID = "6f1c2a9e-5d34-4a1b-9a60-0c1d6a3d7c11";

    @Test
    void inboundMessageIsUniquePerInstituteAndMessageAndOutboundMessageIsUniquePerMessage() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("693")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            jdbc.update("insert into address default values");
            Long addressId = jdbc.queryForObject("select max(id) from address", Long.class);
            jdbc.update("insert into person (name, last_name, dni, email, username, address_id) values ('Seed', 'Person', '30111222', 'seed@example.com', 'seed.person', ?)", addressId);
            Long personId = jdbc.queryForObject("select max(id) from person", Long.class);
            jdbc.update("insert into platform_institute (name, web_address, created_at, created_by_id) values ('Instituto Norte', 'https://norte.example.org', now(), ?)", personId);
            jdbc.update("insert into platform_institute (name, web_address, created_at, created_by_id) values ('Instituto Sur', 'https://sur.example.org', now(), ?)", personId);
            Long northId = jdbc.queryForObject("select id from platform_institute where name = 'Instituto Norte'", Long.class);
            Long southId = jdbc.queryForObject("select id from platform_institute where name = 'Instituto Sur'", Long.class);

            Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target("694").load().migrate();

            String insertInbound = "insert into platform_inbound_message (institute_id, message_id, type, schema_version, created_at, received_at, status, payload) values (?, ?::uuid, 'FEEDBACK', 1, now(), now(), 'NEW', '{}'::jsonb)";
            jdbc.update(insertInbound, northId, MESSAGE_ID);
            jdbc.update(insertInbound, southId, MESSAGE_ID);
            assertThatThrownBy(() -> jdbc.update(insertInbound, northId, MESSAGE_ID)).isInstanceOf(DataIntegrityViolationException.class);

            String insertOutbound = "insert into platform_outbound_message (message_id, type, schema_version, created_at, payload, next_attempt_at) values (?::uuid, 'FEEDBACK', 1, now(), '{}'::jsonb, now())";
            jdbc.update(insertOutbound, MESSAGE_ID);
            assertThatThrownBy(() -> jdbc.update(insertOutbound, MESSAGE_ID)).isInstanceOf(DataIntegrityViolationException.class);
            assertThat(jdbc.queryForObject("select attempts from platform_outbound_message", Integer.class)).isZero();
            assertThat(jdbc.queryForObject("select sent_at from platform_outbound_message", java.sql.Timestamp.class)).isNull();
        }
    }
}
