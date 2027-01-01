package com.red_escuela.backend.academicstructure;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("migration")
class CourseEditionDatesMigrationTest {

    @Test
    void existingCourseCyclesTakeTheirTermDatesAndCourseRegistrationWindow() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("768")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            seed(jdbc);

            migrateTo(dataSource, "778");

            assertThat(cycle(jdbc, 1)).containsEntry("start_date", Date.valueOf(LocalDate.of(2027, 3, 1)))
                    .containsEntry("end_date", Date.valueOf(LocalDate.of(2027, 12, 15)))
                    .containsEntry("registration_start", Timestamp.valueOf(LocalDateTime.of(2027, 2, 1, 0, 0)))
                    .containsEntry("registration_end", Timestamp.valueOf(LocalDateTime.of(2027, 2, 28, 0, 0)));
            assertThat(cycle(jdbc, 2)).containsEntry("start_date", Date.valueOf(LocalDate.of(2027, 3, 1)))
                    .containsEntry("registration_start", null)
                    .containsEntry("registration_end", null);
            assertThat(cycle(jdbc, 3)).containsEntry("start_date", null).containsEntry("registration_end", null);
        }
    }

    @Test
    void careerCyclesCannotGetOwnDatesAndCourseDatesKeepTheirOrder() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("768")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            seed(jdbc);
            migrateTo(dataSource, "778");

            assertThatThrownBy(() -> jdbc.update("update academic_offering_cycle set start_date = date '2027-05-01' where id = 3"))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update("update academic_offering_cycle set end_date = date '2027-01-01' where id = 1"))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    private void migrateTo(MigrationTestDatabase dataSource, String version) {
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target(version).load().migrate();
    }

    private Map<String, Object> cycle(JdbcTemplate jdbc, long id) {
        return jdbc.queryForMap("select start_date, end_date, registration_start, registration_end "
                + "from academic_offering_cycle where id = ?", id);
    }

    private void seed(JdbcTemplate jdbc) {
        for (String table : new String[]{"term", "course", "academic_offering_cycle"}) {
            jdbc.execute("alter table " + table + " disable trigger all");
        }
        jdbc.update("insert into term (id, year_number, status, start_date, end_date, enrollment_start, enrollment_end) "
                + "overriding system value values (1, 2027, 'ACTIVE', timestamp '2027-03-01 00:00', "
                + "timestamp '2027-12-15 00:00', timestamp '2027-02-01 00:00', timestamp '2027-02-28 00:00')");
        jdbc.update("insert into course (id, term_id, currency, registration_start, registration_end) overriding system value "
                + "values (1, 1, 'ARS', timestamp '2027-02-01 00:00', timestamp '2027-02-28 00:00')");
        jdbc.update("insert into course (id, term_id, currency, registration_start, registration_end) overriding system value "
                + "values (2, 1, 'ARS', timestamp '2027-03-01 00:00', timestamp '2027-02-01 00:00')");
        jdbc.update("insert into academic_offering_cycle (id, term_id, course_id, status, created_by, created_at) "
                + "overriding system value values (1, 1, 1, 'APPROVED', 1, now()), (2, 1, 2, 'DRAFT', 1, now())");
        jdbc.update("insert into academic_offering_cycle (id, term_id, program_id, status, created_by, created_at) "
                + "overriding system value values (3, 1, 1, 'APPROVED', 1, now())");
    }
}
