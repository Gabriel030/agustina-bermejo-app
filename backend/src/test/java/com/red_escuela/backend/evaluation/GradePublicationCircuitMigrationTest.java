package com.red_escuela.backend.evaluation;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("migration")
class GradePublicationCircuitMigrationTest {

    private static final String BEFORE_CIRCUIT = "548";

    private JdbcTemplate migrated(MigrationTestDatabase dataSource) {
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").load().migrate();
        return new JdbcTemplate(dataSource);
    }

    @Test
    void existingSubjectsAndCourseSubjectsKeepTheDirectCircuit() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(BEFORE_CIRCUIT)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            jdbc.update("insert into subject (name, code) values ('Materia existente', 'MC-1')");
            jdbc.execute("alter table course_subject alter column course_id drop not null");
            jdbc.update("insert into course_subject (name) values ('Curso existente')");

            migrated(dataSource);

            assertThat(jdbc.queryForObject(
                    "select grade_publication_circuit from subject where code = 'MC-1'", String.class)).isEqualTo("DIRECT");
            assertThat(jdbc.queryForObject(
                    "select grade_publication_circuit from course_subject where name = 'Curso existente'", String.class)).isEqualTo("DIRECT");
        }
    }

    @Test
    void existingPublicationsAreUntouchedAndNoSubmissionIsCreated() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(BEFORE_CIRCUIT)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            jdbc.update("insert into section_grade_item_publication (section_kind, section_id, grade_item_type, sequence_number, published_at) "
                    + "values ('PROGRAM', 10, 'EXAM', 1, now())");

            JdbcTemplate after = migrated(dataSource);

            assertThat(after.queryForObject("select count(*) from section_grade_item_publication", Integer.class)).isEqualTo(1);
            assertThat(after.queryForObject("select count(*) from section_grade_item_submission", Integer.class)).isZero();
            assertThat(after.queryForObject("select count(*) from section_grade_item_submission_audit", Integer.class)).isZero();
        }
    }

    @Test
    void theCircuitOfASubjectOnlyAcceptsTheKnownValues() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(BEFORE_CIRCUIT)) {
            JdbcTemplate jdbc = migrated(dataSource);
            jdbc.update("insert into subject (name, code, grade_publication_circuit) values ('Con autorizacion', 'MC-2', 'SECRETARIAT_AUTHORIZATION')");
            jdbc.execute("alter table course_subject alter column course_id drop not null");

            assertThatThrownBy(() -> jdbc.update(
                    "insert into subject (name, code, grade_publication_circuit) values ('Invalida', 'MC-3', 'OTHER')"))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update(
                    "insert into course_subject (name, grade_publication_circuit) values ('Invalido', 'OTHER')"))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    @Test
    void aSectionEvaluationHasASingleSubmissionAndAReturnedOneNeedsItsReason() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(BEFORE_CIRCUIT)) {
            JdbcTemplate jdbc = migrated(dataSource);
            jdbc.update("insert into section_grade_item_submission (section_kind, section_id, grade_item_type, sequence_number, status, submitted_at) "
                    + "values ('PROGRAM', 10, 'EXAM', 1, 'PENDING_AUTHORIZATION', now())");

            assertThatThrownBy(() -> jdbc.update(
                    "insert into section_grade_item_submission (section_kind, section_id, grade_item_type, sequence_number, status, submitted_at) "
                            + "values ('PROGRAM', 10, 'EXAM', 1, 'PENDING_AUTHORIZATION', now())"))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update(
                    "insert into section_grade_item_submission (section_kind, section_id, grade_item_type, sequence_number, status, submitted_at, returned_at) "
                            + "values ('PROGRAM', 10, 'EXAM', 2, 'RETURNED', now(), now())"))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update(
                    "insert into section_grade_item_submission (section_kind, section_id, grade_item_type, sequence_number, status, submitted_at, return_reason) "
                            + "values ('PROGRAM', 10, 'EXAM', 3, 'PENDING_AUTHORIZATION', now(), 'Motivo suelto')"))
                    .isInstanceOf(DataIntegrityViolationException.class);
            jdbc.update("insert into section_grade_item_submission (section_kind, section_id, grade_item_type, sequence_number, status, submitted_at, returned_at, return_reason) "
                    + "values ('PROGRAM', 10, 'EXAM', 4, 'RETURNED', now(), now(), 'Falta cargar una nota')");
        }
    }

    @Test
    void theSubmissionHistoryOnlyAcceptsTheKnownActions() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(BEFORE_CIRCUIT)) {
            JdbcTemplate jdbc = migrated(dataSource);
            for (String action : new String[] {"SUBMITTED", "RETURNED", "PUBLISHED"}) {
                jdbc.update("insert into section_grade_item_submission_audit (section_kind, section_id, grade_item_type, sequence_number, action, occurred_at) "
                        + "values ('COURSE', 20, 'TP', 1, ?, now())", action);
            }

            assertThatThrownBy(() -> jdbc.update(
                    "insert into section_grade_item_submission_audit (section_kind, section_id, grade_item_type, sequence_number, action, occurred_at) "
                            + "values ('COURSE', 20, 'TP', 1, 'DELETED', now())"))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }
}
