package com.red_escuela.backend.billing.authorization;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("migration")
class AuthorizationRequestRequiredPermissionMigrationTest {

    private static final String DECIDE_PERMISSION = "billing.decide_authorization_request";

    @Test
    void pendingRequestsKeepTheirStateAndRequireTheDecidePermissionAfterTheMigration() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("705")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            jdbc.execute("alter table authorization_request disable trigger all");
            insertRequest(jdbc, "DIRECTOR", "PENDING");
            insertRequest(jdbc, "DIRECTOR_OR_ADMINISTRATIVE", "PENDING");
            insertRequest(jdbc, "DIRECTOR", "APPROVED");

            Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").load().migrate();

            List<String> permissions = jdbc.queryForList("select required_permission from authorization_request order by id", String.class);
            assertThat(permissions).containsExactly(DECIDE_PERMISSION, DECIDE_PERMISSION, DECIDE_PERMISSION);
            assertThat(jdbc.queryForList("select status from authorization_request order by id", String.class))
                    .containsExactly("PENDING", "PENDING", "APPROVED");
            assertThatThrownBy(() -> insertRequestWithPermission(jdbc, "DIRECTOR")).isInstanceOf(DataIntegrityViolationException.class);
            assertThat(jdbc.queryForObject("select count(*) from information_schema.columns "
                    + "where table_name = 'authorization_request' and column_name = 'required_role'", Integer.class)).isZero();
        }
    }

    private static void insertRequest(JdbcTemplate jdbc, String requiredRole, String status) {
        jdbc.update("insert into authorization_request (operation_type, operation_payload, required_role, reason, status, requested_by_id, requested_at) "
                + "values ('CANCEL_INVOICE', '{}'::jsonb, ?, 'Baja', ?, 1, now())", requiredRole, status);
    }

    private static void insertRequestWithPermission(JdbcTemplate jdbc, String requiredPermission) {
        jdbc.update("insert into authorization_request (operation_type, operation_payload, required_permission, reason, status, requested_by_id, requested_at) "
                + "values ('CANCEL_INVOICE', '{}'::jsonb, ?, 'Baja', 'PENDING', 1, now())", requiredPermission);
    }
}
