package com.red_escuela.backend.academicstructure.cohort;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import com.red_escuela.backend.testsupport.SlowTest;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SlowTest(reason = "Levanta su propio Postgres y migra hasta la versión previa al código de cohorte para probar el backfill y la unicidad por carrera")
@Tag("migration")
class ProgramCohortCodeMigrationTest {

    private static Long insertProgram(JdbcTemplate jdbc, String name) {
        Long programId = jdbc.queryForObject("insert into program (name, status, total_years, currency) values (?, 'ACTIVE', 1, 'ARS') returning id", Long.class, name);
        jdbc.update("insert into curriculum_plan (program_id, version_number, name, status, valid_from, total_credits_required) values (?, 1, 'Plan', 'ACTIVE', date '2000-01-01', 0)", programId);
        return programId;
    }

    private static void insertPerson(JdbcTemplate jdbc) {
        jdbc.update("insert into address default values");
        jdbc.update("insert into person (name, last_name, dni, email, username, address_id) values ('Seed', 'Person', '30111222', 'seed@example.com', 'seed.person', (select max(id) from address))");
    }

    private static Long insertTerm(JdbcTemplate jdbc, int year, String type) {
        return jdbc.queryForObject("insert into term (year_number, type, status, start_date, end_date, enrollment_start, enrollment_end) values (?, ?, 'ACTIVE', "
                + "timestamp '2027-03-01 00:00:00', timestamp '2027-12-15 00:00:00', timestamp '2000-01-01 00:00:00', timestamp '2999-12-31 00:00:00') returning id", Long.class, year, type);
    }

    private static Long insertCohort(JdbcTemplate jdbc, Long programId, Long termId, String intake, String cursadaStart) {
        return jdbc.queryForObject("insert into program_cohort (program_id, term_id, plan_id, intake, admission_start, admission_end, cursada_start, created_by_id, created_at, opened_at) "
                + "values (?, ?, (select id from curriculum_plan where program_id = ? limit 1), ?, date '2020-01-01', date '2020-02-01', ?::date, (select min(id) from person), now(), now()) returning id",
                Long.class, programId, termId, programId, intake, cursadaStart);
    }

    private static String codeOf(JdbcTemplate jdbc, Long cohortId) {
        return jdbc.queryForObject("select code from program_cohort where id = ?", String.class, cohortId);
    }

    @Test
    void backfillsEveryCohortWithTheYearAndIntakeCodeAndKeepsItUniquePerProgram() {
        try (MigrationTestDatabase database = MigrationTestDatabase.migratedTo("538")) {
            JdbcTemplate jdbc = new JdbcTemplate(database);
            insertPerson(jdbc);
            Long programA = insertProgram(jdbc, "Enfermería");
            Long programB = insertProgram(jdbc, "Radiología");
            Long firstTerm = insertTerm(jdbc, 2020, "ANNUAL");
            Long secondTermOfTheSameYear = insertTerm(jdbc, 2020, "FIRST_SEMESTER");
            Long firstIntake = insertCohort(jdbc, programA, firstTerm, "FIRST", "2020-03-01");
            Long secondIntake = insertCohort(jdbc, programA, firstTerm, "SECOND", "2020-08-01");
            Long sameYearAndIntake = insertCohort(jdbc, programA, secondTermOfTheSameYear, "FIRST", "2020-03-15");
            Long otherProgram = insertCohort(jdbc, programB, firstTerm, "FIRST", "2020-03-01");

            Flyway.configure().dataSource(database).locations("classpath:db/migration").load().migrate();

            assertThat(List.of(codeOf(jdbc, firstIntake), codeOf(jdbc, secondIntake), codeOf(jdbc, sameYearAndIntake), codeOf(jdbc, otherProgram)))
                    .containsExactly("2020-1C", "2020-2C", "2020-1C-2", "2020-1C");
            assertThat(jdbc.queryForObject("select count(*) from program_cohort where code is null", Long.class)).isZero();
        }
    }

    @Test
    void rejectsTwoCohortsOfTheSameProgramWithTheSameCode() {
        try (MigrationTestDatabase database = MigrationTestDatabase.migratedTo("538")) {
            JdbcTemplate jdbc = new JdbcTemplate(database);
            insertPerson(jdbc);
            Long program = insertProgram(jdbc, "Enfermería");
            Long firstTerm = insertTerm(jdbc, 2020, "ANNUAL");
            Long secondTerm = insertTerm(jdbc, 2021, "ANNUAL");
            Long first = insertCohort(jdbc, program, firstTerm, "FIRST", "2020-03-01");
            Long second = insertCohort(jdbc, program, secondTerm, "FIRST", "2021-03-01");
            Flyway.configure().dataSource(database).locations("classpath:db/migration").load().migrate();

            assertThatThrownBy(() -> jdbc.update("update program_cohort set code = ? where id = ?", codeOf(jdbc, first), second))
                    .isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("uk_program_cohort_program_code");
        }
    }
}
