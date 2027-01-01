package com.red_escuela.backend.academicstructure;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("migration")
class CourseScheduleDatesMigrationTest {

    @Test
    void existingSlotsAreRecalculatedWithTheEditionDatesAndFollowTheirChanges() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("785")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            seed(jdbc);

            Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target("790").load().migrate();

            assertThat(period(jdbc, 1)).isEqualTo("[\"2027-03-01 00:00:00\",\"2027-05-31 23:59:59\"]");
            assertThat(period(jdbc, 2)).isEqualTo("[\"2027-03-01 00:00:00\",\"2027-12-15 00:00:00\"]");

            insertSection(jdbc, 3, 3, "2027-06-01", "2027-08-31");
            insertSlot(jdbc, 3, 3);
            assertThat(jdbc.queryForObject("select count(*) from section_schedule_slot where classroom_id = 1", Integer.class))
                    .isEqualTo(2);
            assertThatThrownBy(() -> jdbc.update("update academic_offering_cycle set start_date = date '2027-05-01' where id = 3"))
                    .isInstanceOf(DataIntegrityViolationException.class);

            jdbc.update("update academic_offering_cycle set end_date = date '2027-07-31' where id = 3");
            assertThat(period(jdbc, 3)).isEqualTo("[\"2027-06-01 00:00:00\",\"2027-07-31 23:59:59\"]");
        }
    }

    private String period(JdbcTemplate jdbc, long slotId) {
        return jdbc.queryForObject("select term_period::text from section_schedule_slot where id = ?", String.class, slotId);
    }

    private void seed(JdbcTemplate jdbc) {
        for (String table : new String[]{"term", "academic_offering_cycle", "course_section"}) {
            jdbc.execute("alter table " + table + " disable trigger all");
        }
        jdbc.update("insert into term (id, year_number, status, start_date, end_date, enrollment_start, enrollment_end) "
                + "overriding system value values (1, 2027, 'ACTIVE', timestamp '2027-03-01 00:00', "
                + "timestamp '2027-12-15 00:00', timestamp '2027-02-01 00:00', timestamp '2027-02-28 00:00')");
        jdbc.update("insert into classroom (id, name, capacity) overriding system value values (1, 'Aula A', 20), (2, 'Aula B', 20)");
        insertSection(jdbc, 1, 1, "2027-03-01", "2027-05-31");
        insertSection(jdbc, 2, 2, null, null);
        insertSlot(jdbc, 1, 1);
        jdbc.update("insert into section_schedule_slot (id, course_section_id, classroom_id, day_of_week, start_time, end_time) "
                + "overriding system value values (2, 2, 2, 'MONDAY', '08:00', '10:00')");
    }

    private void insertSection(JdbcTemplate jdbc, long id, long courseId, String start, String end) {
        jdbc.update("insert into academic_offering_cycle (id, term_id, course_id, status, created_by, created_at, start_date, end_date) "
                + "overriding system value values (?, 1, ?, 'APPROVED', 1, now(), ?::date, ?::date)", id, courseId, start, end);
        jdbc.update("insert into course_section (id, course_subject_id, term_id, name, status, academic_offering_cycle_id) "
                + "overriding system value values (?, 1, 1, 'Comision', 'ACTIVE', ?)", id, id);
    }

    private void insertSlot(JdbcTemplate jdbc, long id, long sectionId) {
        jdbc.update("insert into section_schedule_slot (id, course_section_id, classroom_id, day_of_week, start_time, end_time) "
                + "overriding system value values (?, ?, 1, 'MONDAY', '08:00', '10:00')", id, sectionId);
    }
}
