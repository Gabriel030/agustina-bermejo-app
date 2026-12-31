package com.red_escuela.backend.enrollment;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("migration")
class CourseEnrollmentEditionMigrationTest {

    private static final String[] SEEDED_TABLES = {"term", "course", "course_subject", "course_section",
            "course_enrollment", "course_enrollment_application", "course_section_enrollment",
            "academic_offering_cycle", "person", "person_role"};

    @Test
    void existingEnrollmentsAndApplicationsAreLinkedToAnEditionOfTheirCourse() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("782")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            seed(jdbc);

            Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target("784").load().migrate();

            Map<String, Object> created = editionOfEnrollment(jdbc, 1);
            assertThat(created).containsEntry("status", "APPROVED").containsEntry("course_id", 1L)
                    .containsEntry("term_id", 1L).containsEntry("teaching_mode", "ONLINE")
                    .containsEntry("capacity", 25).containsEntry("created_by", 902L);
            assertThat(created.get("registration_start")).isNotNull();
            assertThat(applicationEdition(jdbc, 1)).isEqualTo(created.get("id"));

            Map<String, Object> invertedWindow = editionOfEnrollment(jdbc, 2);
            assertThat(invertedWindow.get("registration_start")).isNull();
            assertThat(invertedWindow.get("registration_end")).isNull();

            assertThat(editionOfEnrollment(jdbc, 3)).containsEntry("status", "APPROVED").containsEntry("course_id", 3L);
            assertThat(editionOfEnrollment(jdbc, 3).get("id")).isNotEqualTo(300L);

            Long legacyEdition = sectionEdition(jdbc, 40);
            assertThat(legacyEdition).isNotNull();
            assertThat(editionOfEnrollment(jdbc, 4).get("id")).isEqualTo(legacyEdition);
            assertThat(sectionEdition(jdbc, 41)).isEqualTo(legacyEdition);

            assertThat(editionOfEnrollment(jdbc, 5).get("id")).isEqualTo(501L);

            assertThat(jdbc.queryForObject("select count(*) from academic_offering_cycle where course_id = 6", Integer.class))
                    .isZero();
            assertThat(editionOfEnrollment(jdbc, 7).get("id")).isEqualTo(700L);
            assertThat(jdbc.queryForObject("select count(*) from academic_offering_cycle where course_id = 7", Integer.class))
                    .isEqualTo(1);
            assertThat(sectionEdition(jdbc, 60)).isNull();

            assertThatThrownBy(() -> jdbc.update("update course_enrollment set academic_offering_cycle_id = 700 where id = 1"))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update("update course_enrollment_application set academic_offering_cycle_id = 700 where id = 1"))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    @Test
    void enrollmentsCreatedWithoutEditionAfterTheFirstBackfillAreLinkedByTheSecondOne() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("782")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            seed(jdbc);
            Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target("784").load().migrate();
            jdbc.execute("alter table course_enrollment disable trigger all");
            enrollment(jdbc, 6, 6);
            jdbc.execute("alter table course_enrollment enable trigger all");

            Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target("785").load().migrate();

            assertThat(editionOfEnrollment(jdbc, 6)).containsEntry("status", "APPROVED").containsEntry("course_id", 6L);
            assertThat(editionOfEnrollment(jdbc, 7).get("id")).isEqualTo(700L);
        }
    }

    private Map<String, Object> editionOfEnrollment(JdbcTemplate jdbc, long enrollmentId) {
        return jdbc.queryForMap("select c.* from course_enrollment e join academic_offering_cycle c "
                + "on c.id = e.academic_offering_cycle_id where e.id = ?", enrollmentId);
    }

    private Object applicationEdition(JdbcTemplate jdbc, long applicationId) {
        return jdbc.queryForObject("select academic_offering_cycle_id from course_enrollment_application where id = ?",
                Long.class, applicationId);
    }

    private Long sectionEdition(JdbcTemplate jdbc, long sectionId) {
        return jdbc.queryForObject("select academic_offering_cycle_id from course_section where id = ?", Long.class, sectionId);
    }

    private void seed(JdbcTemplate jdbc) {
        for (String table : SEEDED_TABLES) {
            jdbc.execute("alter table " + table + " disable trigger all");
        }
        for (int id = 1; id <= 2; id++) {
            jdbc.update("insert into term (id, year_number, status, start_date, end_date, enrollment_start, enrollment_end) "
                    + "overriding system value values (?, ?, 'ACTIVE', timestamp '2027-03-01 00:00', "
                    + "timestamp '2027-12-15 00:00', timestamp '2027-02-01 00:00', timestamp '2027-02-28 00:00')", id, 2026 + id);
        }
        for (long person : List.of(901L, 902L)) {
            jdbc.update("insert into address (id) overriding system value values (?)", person);
            jdbc.update("insert into person (id, name, last_name, address_id) overriding system value values (?, 'Persona', 'Prueba', ?)", person, person);
        }
        jdbc.update("insert into person_role (person_id, role_id) select 902, id from role where name = 'DIRECTOR'");
        for (long course = 1; course <= 7; course++) {
            jdbc.update("insert into course (id, term_id, currency, teaching_mode, capacity, registration_start, registration_end) "
                    + "overriding system value values (?, 1, 'ARS', 'ONLINE', 25, timestamp '2027-02-01 00:00', timestamp '2027-02-28 00:00')", course);
            jdbc.update("insert into course_subject (id, course_id, name) overriding system value values (?, ?, 'Modulo')",
                    course, course);
        }
        jdbc.update("update course set registration_start = timestamp '2027-03-10 00:00' where id = 2");
        enrollment(jdbc, 1, 1);
        application(jdbc, 1, 1);
        enrollment(jdbc, 2, 2);
        edition(jdbc, 300, 3, 1, "DRAFT");
        enrollment(jdbc, 3, 3);
        section(jdbc, 40, 4, 1, "ACTIVE", null);
        section(jdbc, 41, 4, 1, "INACTIVE", null);
        enrollment(jdbc, 4, 4);
        sectionEnrollment(jdbc, 4, 40, "ENROLLED");
        edition(jdbc, 500, 5, 1, "APPROVED");
        edition(jdbc, 501, 5, 2, "APPROVED");
        section(jdbc, 50, 5, 1, "ACTIVE", 500L);
        section(jdbc, 51, 5, 2, "ACTIVE", 501L);
        enrollment(jdbc, 5, 5);
        sectionEnrollment(jdbc, 5, 50, "WITHDRAWN");
        sectionEnrollment(jdbc, 5, 51, "ENROLLED");
        section(jdbc, 60, 6, 1, "INACTIVE", null);
        edition(jdbc, 700, 7, 1, "CLOSED");
        enrollment(jdbc, 7, 7);
        for (String table : SEEDED_TABLES) {
            jdbc.execute("alter table " + table + " enable trigger all");
        }
    }

    private void enrollment(JdbcTemplate jdbc, long id, long courseId) {
        jdbc.update("insert into course_enrollment (id, student_id, course_id, status, enrollment_date) "
                + "overriding system value values (?, ?, ?, 'ENROLLED', now())", id, id, courseId);
    }

    private void application(JdbcTemplate jdbc, long id, long courseId) {
        jdbc.update("insert into course_enrollment_application (id, student_id, course_id) "
                + "overriding system value values (?, ?, ?)", id, id, courseId);
    }

    private void edition(JdbcTemplate jdbc, long id, long courseId, long termId, String status) {
        jdbc.update("insert into academic_offering_cycle (id, term_id, course_id, status, created_by, created_at) "
                + "overriding system value values (?, ?, ?, ?, 1, now())", id, termId, courseId, status);
    }

    private void section(JdbcTemplate jdbc, long id, long courseSubjectId, long termId, String status, Long editionId) {
        jdbc.update("insert into course_section (id, course_subject_id, term_id, status, academic_offering_cycle_id, name) "
                + "overriding system value values (?, ?, ?, ?, ?, 'A')", id, courseSubjectId, termId, status, editionId);
    }

    private void sectionEnrollment(JdbcTemplate jdbc, long enrollmentId, long sectionId, String status) {
        jdbc.update("insert into course_section_enrollment (course_enrollment_id, student_id, course_section_id, status, "
                + "attempt_number, enrolled_at) values (?, ?, ?, ?, 1, now())", enrollmentId, enrollmentId, sectionId, status);
    }
}
