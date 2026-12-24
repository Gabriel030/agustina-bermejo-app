package com.red_escuela.backend.identity;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import javax.sql.DataSource;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("migration")
class SubdirectorPermissionsMigrationTest {

    private static final String PREVIOUS_VERSION = "693";
    private static final String MIGRATION_VERSION = "694";
    private static final String OLD_INHERITED_ROLE = "ADMINISTRATIVO";
    private static final Set<String> OLD_NOT_INHERITED_CODES = Set.of(
            "identity.read_student_withdrawal_reason",
            "document.debt-exception.issue",
            "academicstructure.manage_preceptor_coverage");

    @Test
    void givenSubdirectorInheritingAdministrativo_whenMigrating_thenItsGrantsAreExactlyItsOwnPlusTheInheritedOnesTheOldGateAllowed() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            Set<String> own = codesOf(jdbc, "SUBDIRECTOR");
            Set<String> inherited = codesOf(jdbc, OLD_INHERITED_ROLE);
            Set<String> expected = new TreeSet<>(own);
            inherited.stream().filter(code -> !OLD_NOT_INHERITED_CODES.contains(code)).forEach(expected::add);

            migrate(dataSource);

            assertThat(inherited).isNotEmpty();
            assertThat(codesOf(jdbc, "SUBDIRECTOR")).isEqualTo(expected);
            assertThat(baseCodesOf(jdbc, "SUBDIRECTOR")).containsAll(difference(expected, own));
        }
    }

    @Test
    void givenEditedAdministrativoGrid_whenMigrating_thenSubdirectorCopiesTheEditedEffectiveSet() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            String removed = codesOf(jdbc, OLD_INHERITED_ROLE).stream()
                    .filter(code -> !OLD_NOT_INHERITED_CODES.contains(code))
                    .findFirst()
                    .orElseThrow();
            jdbc.update("delete from role_permission where role = ? and permission_id = (select id from permission where code = ?)",
                    OLD_INHERITED_ROLE, removed);
            Set<String> own = codesOf(jdbc, "SUBDIRECTOR");
            Set<String> inherited = codesOf(jdbc, OLD_INHERITED_ROLE);
            Set<String> expected = new TreeSet<>(own);
            inherited.stream().filter(code -> !OLD_NOT_INHERITED_CODES.contains(code)).forEach(expected::add);

            migrate(dataSource);

            Set<String> after = codesOf(jdbc, "SUBDIRECTOR");
            assertThat(after).isEqualTo(expected);
            assertThat(after.contains(removed)).isEqualTo(own.contains(removed));
        }
    }

    @Test
    void givenMigratedSchema_whenReadingSubdirector_thenTheNonInheritedCodesAreNotCopied() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            Set<String> ownBefore = codesOf(jdbc, "SUBDIRECTOR");

            migrate(dataSource);

            Set<String> after = codesOf(jdbc, "SUBDIRECTOR");
            OLD_NOT_INHERITED_CODES.stream()
                    .filter(code -> !ownBefore.contains(code))
                    .forEach(code -> assertThat(after).doesNotContain(code));
        }
    }

    @Test
    void givenMigratedSchema_whenRunningTheMigrationScriptAgain_thenNothingChanges() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            migrate(dataSource);
            Set<String> before = codesOf(jdbc, "SUBDIRECTOR");
            Set<String> baseBefore = baseCodesOf(jdbc, "SUBDIRECTOR");

            new ResourceDatabasePopulator(new ClassPathResource("db/migration/V694__subdirector_permissions_materialized.sql")).execute(dataSource);

            assertThat(codesOf(jdbc, "SUBDIRECTOR")).isEqualTo(before);
            assertThat(baseCodesOf(jdbc, "SUBDIRECTOR")).isEqualTo(baseBefore);
        }
    }

    private static Set<String> difference(Set<String> left, Set<String> right) {
        Set<String> result = new TreeSet<>(left);
        result.removeAll(right);
        return result;
    }

    private static Set<String> codesOf(JdbcTemplate jdbc, String role) {
        return new TreeSet<>(jdbc.queryForList("""
                select permission.code from role_permission
                join permission on permission.id = role_permission.permission_id
                where role_permission.role = ?""", String.class, role));
    }

    private static Set<String> baseCodesOf(JdbcTemplate jdbc, String role) {
        return new TreeSet<>(jdbc.queryForList("""
                select permission.code from role_base_permission
                join role on role.id = role_base_permission.role_id
                join permission on permission.id = role_base_permission.permission_id
                where role.name = ?""", String.class, role));
    }

    private void migrate(DataSource dataSource) {
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target(MIGRATION_VERSION).load().migrate();
    }
}
