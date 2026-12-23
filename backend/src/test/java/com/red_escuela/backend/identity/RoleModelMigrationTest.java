package com.red_escuela.backend.identity;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("migration")
class RoleModelMigrationTest {

    private static final String PREVIOUS_VERSION = "690";
    private static final Set<String> ROLE_NAMES = Set.of(
            "DIRECTOR", "SUBDIRECTOR", "ADMINISTRATIVO", "PRECEPTOR", "DOCENTE", "ALUMNO", "PLATFORM_ADMIN");

    @Test
    void givenEditedGrid_whenMigrating_thenRolePermissionPairsByNameAreExactlyTheSame() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            jdbc.update("""
                    delete from role_permission
                    where id = (select min(id) from role_permission where role = 'PRECEPTOR')""");
            jdbc.update("""
                    insert into role_permission (role, permission_id)
                    select 'ALUMNO', min(permission.id) from permission
                    where not exists (select 1 from role_permission where role = 'ALUMNO' and permission_id = permission.id)""");
            Set<String> before = new TreeSet<>(jdbc.queryForList(pairsByNameSql(), String.class));

            migrate(dataSource);

            Set<String> afterByName = new TreeSet<>(jdbc.queryForList(pairsByNameSql(), String.class));
            Set<String> afterByRoleId = new TreeSet<>(jdbc.queryForList("""
                    select role.name || '|' || permission.code
                    from role_permission
                    join role on role.id = role_permission.role_id
                    join permission on permission.id = role_permission.permission_id""", String.class));
            assertThat(before).isNotEmpty();
            assertThat(afterByName).isEqualTo(before);
            assertThat(afterByRoleId).isEqualTo(before);
        }
    }

    @Test
    void givenRolePermissionWithoutRole_whenMigrating_thenTheMigrationAbortsNamingTheOrphan() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            jdbc.update("insert into role_permission (role, permission_id) values ('GHOST_ROLE', (select min(id) from permission))");

            assertThatThrownBy(() -> migrate(dataSource))
                    .isInstanceOf(FlywayException.class)
                    .hasMessageContaining("GHOST_ROLE");
        }
    }

    @Test
    void givenMigratedSchema_whenComparingBaseWithEffective_thenBothSetsAreEqualAndTheDifferenceIsEmpty() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            migrate(dataSource);

            Set<String> effective = new TreeSet<>(jdbc.queryForList(effectivePairsSql(), String.class));
            Set<String> base = new TreeSet<>(jdbc.queryForList(basePairsSql(), String.class));
            List<String> added = jdbc.queryForList(effectivePairsSql() + " except " + basePairsSql(), String.class);
            List<String> removed = jdbc.queryForList(basePairsSql() + " except " + effectivePairsSql(), String.class);
            Set<String> rolesWithBase = new TreeSet<>(jdbc.queryForList("""
                    select role.name from role_base_permission
                    join role on role.id = role_base_permission.role_id""", String.class));

            assertThat(base).isNotEmpty().isEqualTo(effective);
            assertThat(added).isEmpty();
            assertThat(removed).isEmpty();
            assertThat(rolesWithBase).isSubsetOf(ROLE_NAMES);
            assertThat(rolesWithBase).containsExactlyInAnyOrder("DIRECTOR", "SUBDIRECTOR", "ADMINISTRATIVO", "PRECEPTOR", "DOCENTE");
        }
    }

    @Test
    void givenMigratedSchema_whenReadingAuditColumns_thenActorRoleAdmitsFiftyCharacters() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            migrate(dataSource);

            List<Integer> lengths = jdbc.queryForList("""
                    select character_maximum_length from information_schema.columns
                    where table_schema = current_schema() and column_name = 'actor_role'
                      and table_name in ('audit_log', 'audit_log_archive')""", Integer.class);

            assertThat(lengths).containsExactly(50, 50);
        }
    }

    @Test
    void givenRoleWithGrantsAndBase_whenDeletingTheRole_thenItsEffectiveBaseAndManagesRowsDisappear() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            migrate(dataSource);
            Long roleId = jdbc.queryForObject("insert into role (name, label) values ('TEMPORARY_ROLE', 'Temporal') returning id", Long.class);
            Long permissionId = jdbc.queryForObject("select min(id) from permission", Long.class);
            jdbc.update("insert into role_permission (role, role_id, permission_id) values ('TEMPORARY_ROLE', ?, ?)", roleId, permissionId);
            jdbc.update("insert into role_base_permission (role_id, permission_id) values (?, ?)", roleId, permissionId);
            jdbc.update("insert into role_manages (actor_role_id, target_role_id) select ?, id from role where name = 'DOCENTE'", roleId);

            jdbc.update("delete from role where id = ?", roleId);

            assertThat(jdbc.queryForObject("select count(*) from role_permission where role_id = ?", Integer.class, roleId)).isZero();
            assertThat(jdbc.queryForObject("select count(*) from role_base_permission where role_id = ?", Integer.class, roleId)).isZero();
            assertThat(jdbc.queryForObject("select count(*) from role_manages where actor_role_id = ?", Integer.class, roleId)).isZero();
        }
    }

    @Test
    void givenMigratedSchema_whenInsertingADuplicateRoleIdPermissionPair_thenTheUniqueConstraintRejectsIt() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            migrate(dataSource);

            assertThatThrownBy(() -> jdbc.update("""
                    insert into role_permission (role, role_id, permission_id)
                    select 'OTHER_NAME', role_id, permission_id from role_permission limit 1"""))
                    .hasMessageContaining("uk_role_permission_role_id");
        }
    }

    @Test
    void givenMigratedSchema_whenInsertingAGrantByRoleNameOnly_thenRoleIdIsFilledFromTheRoleName() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            migrate(dataSource);
            jdbc.update("delete from role_permission where role = 'DOCENTE' and permission_id = (select min(id) from permission)");

            jdbc.update("insert into role_permission (role, permission_id) values ('DOCENTE', (select min(id) from permission))");

            Long filledRoleId = jdbc.queryForObject("""
                    select role_id from role_permission
                    where role = 'DOCENTE' and permission_id = (select min(id) from permission)""", Long.class);
            Long docenteId = jdbc.queryForObject("select id from role where name = ?", Long.class, "DOCENTE");
            assertThat(filledRoleId).isEqualTo(docenteId);
        }
    }

    private void migrate(DataSource dataSource) {
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target("691").load().migrate();
    }

    private String pairsByNameSql() {
        return """
                select role_permission.role || '|' || permission.code
                from role_permission
                join permission on permission.id = role_permission.permission_id""";
    }

    private String effectivePairsSql() {
        return """
                select role.name || '|' || permission.code
                from role_permission
                join role on role.id = role_permission.role_id
                join permission on permission.id = role_permission.permission_id""";
    }

    private String basePairsSql() {
        return """
                select role.name || '|' || permission.code
                from role_base_permission
                join role on role.id = role_base_permission.role_id
                join permission on permission.id = role_base_permission.permission_id""";
    }
}
