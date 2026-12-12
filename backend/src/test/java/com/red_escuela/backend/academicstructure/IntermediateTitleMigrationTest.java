package com.red_escuela.backend.academicstructure;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("migration")
class IntermediateTitleMigrationTest {

    private long insertPlan(JdbcTemplate jdbc) {
        Long programId = jdbc.queryForObject(
                "insert into program (name, status, total_years, currency) values ('Carrera', 'ACTIVE', 3, 'ARS') returning id", Long.class);
        return jdbc.queryForObject("insert into curriculum_plan (program_id, version_number, name, status, valid_from)"
                + " values (?, 1, 'Plan v1', 'ACTIVE', date '2020-01-01') returning id", Long.class, programId);
    }

    private void insertTitle(JdbcTemplate jdbc, long planId, String validFrom, String validTo, Integer minCredits) {
        jdbc.update("insert into curriculum_plan_intermediate_title (curriculum_plan_id, name, valid_from, valid_to, min_credits)"
                + " values (?, 'Técnico', ?::date, ?::date, ?)", planId, validFrom, validTo, minCredits);
    }

    @Test
    void validityEndingBeforeItStartsIsRejectedByTheDatabase() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("556")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            long planId = insertPlan(jdbc);

            assertThatThrownBy(() -> insertTitle(jdbc, planId, "2026-03-01", "2026-02-28", 10))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatCode(() -> insertTitle(jdbc, planId, "2026-03-01", "2026-03-01", 10)).doesNotThrowAnyException();
            assertThatCode(() -> insertTitle(jdbc, planId, "2026-03-01", null, null)).doesNotThrowAnyException();
        }
    }

    @Test
    void nonPositiveMinimumCreditsAreRejected() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("556")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            long planId = insertPlan(jdbc);

            assertThatThrownBy(() -> insertTitle(jdbc, planId, "2026-03-01", null, 0))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    @Test
    void deletingThePlanDeletesItsTitlesAndTheirSubjects() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("556")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            long planId = insertPlan(jdbc);
            insertTitle(jdbc, planId, "2026-03-01", null, 10);

            jdbc.update("delete from curriculum_plan where id = ?", planId);

            assertThat(jdbc.queryForObject("select count(*) from curriculum_plan_intermediate_title", Integer.class)).isZero();
        }
    }

    @Test
    void existingPlansAndTheirSubjectsAreUntouchedByTheMigration() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("555")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            long planId = insertPlan(jdbc);
            String planBefore = jdbc.queryForObject("select name || status || valid_from from curriculum_plan where id = ?",
                    String.class, planId);

            Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target("556").load().migrate();

            assertThat(jdbc.queryForObject("select name || status || valid_from from curriculum_plan where id = ?",
                    String.class, planId)).isEqualTo(planBefore);
            assertThat(jdbc.queryForObject("select count(*) from curriculum_plan_intermediate_title", Integer.class)).isZero();
        }
    }
}
