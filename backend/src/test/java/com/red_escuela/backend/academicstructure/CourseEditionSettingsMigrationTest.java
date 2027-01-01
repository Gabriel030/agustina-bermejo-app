package com.red_escuela.backend.academicstructure;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("migration")
class CourseEditionSettingsMigrationTest {

    @Test
    void existingCourseEditionsCopyTheCourseSettingsAndCareerCyclesStayEmpty() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("778")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            seed(jdbc);

            migrate(dataSource);

            assertThat(settings(jdbc, 100)).containsEntry("teaching_mode", "ONLINE").containsEntry("capacity", 25);
            assertThat(settings(jdbc, 200)).containsEntry("teaching_mode", null).containsEntry("capacity", null);
            assertThatThrownBy(() -> jdbc.update("update academic_offering_cycle set capacity = 0 where id = 100"))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update("update academic_offering_cycle set teaching_mode = 'REMOTE' where id = 100"))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update("update academic_offering_cycle set capacity = 10 where id = 200"))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    @Test
    void courseAllowsManyEditionsPerTermButNeverTwoIdenticalDrafts() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("778")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            seed(jdbc);
            migrate(dataSource);

            for (int day = 1; day <= 20; day++) {
                insertCourseDraft(jdbc, "date '2027-04-" + String.format("%02d", day) + "'");
            }
            insertCourseDraft(jdbc, "null");

            assertThatThrownBy(() -> insertCourseDraft(jdbc, "date '2027-04-01'"))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> insertCourseDraft(jdbc, "null"))
                    .isInstanceOf(DataIntegrityViolationException.class);
            jdbc.update("update academic_offering_cycle set status = 'PENDING_APPROVAL' where start_date = date '2027-04-01'");
            assertThatCode(() -> insertCourseDraft(jdbc, "date '2027-04-01'")).doesNotThrowAnyException();
            assertThatThrownBy(() -> jdbc.update("insert into academic_offering_cycle (term_id, program_id, status, "
                    + "created_by, created_at) values (1, 1, 'DRAFT', 1, now())"))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    private void migrate(MigrationTestDatabase dataSource) {
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target("782").load().migrate();
    }

    private void insertCourseDraft(JdbcTemplate jdbc, String startDate) {
        jdbc.update("insert into academic_offering_cycle (term_id, course_id, status, created_by, created_at, start_date) "
                + "values (1, 1, 'DRAFT', 1, now(), " + startDate + ")");
    }

    private Map<String, Object> settings(JdbcTemplate jdbc, long id) {
        return jdbc.queryForMap("select teaching_mode, capacity from academic_offering_cycle where id = ?", id);
    }

    private void seed(JdbcTemplate jdbc) {
        for (String table : new String[]{"term", "course", "academic_offering_cycle"}) {
            jdbc.execute("alter table " + table + " disable trigger all");
        }
        jdbc.update("insert into term (id, year_number, status, start_date, end_date, enrollment_start, enrollment_end) "
                + "overriding system value values (1, 2027, 'ACTIVE', timestamp '2027-03-01 00:00', "
                + "timestamp '2027-12-15 00:00', timestamp '2027-02-01 00:00', timestamp '2027-02-28 00:00')");
        jdbc.update("insert into course (id, term_id, currency, teaching_mode, capacity) overriding system value "
                + "values (1, 1, 'ARS', 'ONLINE', 25)");
        jdbc.update("insert into academic_offering_cycle (id, term_id, course_id, status, created_by, created_at) "
                + "overriding system value values (100, 1, 1, 'APPROVED', 1, now())");
        jdbc.update("insert into academic_offering_cycle (id, term_id, program_id, status, created_by, created_at) "
                + "overriding system value values (200, 1, 1, 'DRAFT', 1, now())");
    }
}
