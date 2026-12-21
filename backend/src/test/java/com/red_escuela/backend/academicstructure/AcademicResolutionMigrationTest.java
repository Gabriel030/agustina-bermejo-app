package com.red_escuela.backend.academicstructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@Tag("migration")
class AcademicResolutionMigrationTest {

    private long insertProgram(JdbcTemplate jdbc) {
        return jdbc.queryForObject(
                "insert into program (name, status, total_years, currency) values ('Carrera', 'ACTIVE', 3, 'ARS') returning id", Long.class);
    }

    private long insertPlan(JdbcTemplate jdbc, long programId, int version, String status, String validFrom) {
        return jdbc.queryForObject("insert into curriculum_plan (program_id, version_number, name, status, valid_from)"
                + " values (?, ?, 'Plan', ?, ?::date) returning id", Long.class, programId, version, status, validFrom);
    }

    private void migrateUpTo(MigrationTestDatabase dataSource, String version) {
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target(version).load().migrate();
    }

    @Test
    void everyExistingPlanReceivesItsOwnPendingResolutionWithTheDateOfItsValidity() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("600")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            long programId = insertProgram(jdbc);
            long expired = insertPlan(jdbc, programId, 1, "EXPIRED", "2020-03-01");
            long active = insertPlan(jdbc, programId, 2, "ACTIVE", "2024-03-01");

            migrateUpTo(dataSource, "629");

            assertThat(jdbc.queryForObject("select count(*) from academic_resolution", Integer.class)).isEqualTo(2);
            assertThat(jdbc.queryForObject("select r.number from curriculum_plan p join academic_resolution r on r.id = p.resolution_id"
                    + " where p.id = ?", String.class, expired)).isEqualTo("SIN-DATOS-" + programId + "-v1");
            assertThat(jdbc.queryForObject("select r.effective_from::text from curriculum_plan p join academic_resolution r"
                    + " on r.id = p.resolution_id where p.id = ?", String.class, active)).isEqualTo("2024-03-01");
            assertThat(jdbc.queryForObject("select count(*) from academic_resolution where data_pending", Integer.class)).isEqualTo(2);
            assertThat(jdbc.queryForObject("select count(*) from curriculum_plan where resolution_id is null", Integer.class)).isZero();
        }
    }

    @Test
    void thePlansOfADatabaseWithoutPlansMigrateWithoutCreatingResolutions() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("629")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);

            assertThat(jdbc.queryForObject("select count(*) from academic_resolution", Integer.class)).isZero();
        }
    }

    @Test
    void theSameIssuerAndNumberCannotBeLoadedTwiceAndAResolutionCannotPointToItself() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("629")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            long id = jdbc.queryForObject("insert into academic_resolution (number, issuer, issued_on, effective_from)"
                    + " values ('854/16', 'DGCyE', date '2016-11-22', date '2017-03-01') returning id", Long.class);

            assertThatThrownBy(() -> jdbc.update("insert into academic_resolution (number, issuer, issued_on, effective_from)"
                    + " values ('854/16', 'DGCyE', date '2016-11-22', date '2017-03-01')"))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update("update academic_resolution set rectifies_resolution_id = id where id = ?", id))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update("update academic_resolution set supersedes_resolution_id = id where id = ?", id))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    @Test
    void theAuditConstraintsAcceptTheNewActionAndEntityType() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("629")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);

            assertThat(jdbc.queryForObject("select pg_get_constraintdef(oid) from pg_constraint where conname = 'ck_audit_log_action'",
                    String.class)).contains("RESOLUTION_CREATED", "RESOLUTION_UPDATED");
            assertThat(jdbc.queryForObject("select pg_get_constraintdef(oid) from pg_constraint where conname = 'ck_audit_log_entity_type'",
                    String.class)).contains("ACADEMIC_RESOLUTION");
        }
    }

    @Test
    void administrativeStaffGetsBothResolutionPermissionsAndTeachersGetNone() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("629")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);

            assertThat(jdbc.queryForObject("select count(*) from role_permission rp join permission p on p.id = rp.permission_id"
                    + " where rp.role = 'ADMINISTRATIVO' and p.code like 'academicstructure.resolution_%'", Integer.class)).isEqualTo(2);
            assertThat(jdbc.queryForObject("select count(*) from role_permission rp join permission p on p.id = rp.permission_id"
                    + " where rp.role = 'DOCENTE' and p.code like 'academicstructure.resolution_%'", Integer.class)).isZero();
        }
    }
}
