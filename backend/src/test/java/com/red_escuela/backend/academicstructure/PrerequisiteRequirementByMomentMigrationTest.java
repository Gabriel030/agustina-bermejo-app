package com.red_escuela.backend.academicstructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@Tag("migration")
class PrerequisiteRequirementByMomentMigrationTest {

    @Test
    void givenExistingPrerequisites_whenMigrated_thenExamAndPromotionRequireApprovalAsBefore() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("732")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            jdbc.execute("alter table program_subject_prerequisite disable trigger all");
            jdbc.execute("alter table program_subject_prerequisite_history disable trigger all");
            jdbc.update("insert into program_subject_prerequisite (program_subject_id, prerequisite_program_subject_id, "
                    + "requirement_type, min_grade) values (1, 2, 'APPROVED', 7)");
            jdbc.update("insert into program_subject_prerequisite (program_subject_id, prerequisite_program_subject_id, "
                    + "requirement_type, min_grade) values (1, 3, 'PASSED_COURSEWORK', 6)");
            jdbc.update("insert into program_subject_prerequisite (program_subject_id, prerequisite_program_subject_id, "
                    + "requirement_type) values (1, 4, 'PASSED_COURSEWORK')");
            jdbc.update("insert into program_subject_prerequisite_history (plan_id, program_subject_id, "
                    + "prerequisite_program_subject_id, relation_kind, requirement_type, action, target_subject_name, "
                    + "prerequisite_subject_name, occurred_at) values (1, 1, 2, 'PREREQUISITE', 'PASSED_COURSEWORK', "
                    + "'CREATED', 'A', 'B', now())");
            jdbc.update("insert into program_subject_prerequisite_history (plan_id, program_subject_id, "
                    + "prerequisite_program_subject_id, relation_kind, action, target_subject_name, "
                    + "prerequisite_subject_name, occurred_at) values (1, 1, 2, 'COREQUISITE', 'CREATED', 'A', 'B', now())");

            Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").load().migrate();

            List<Map<String, Object>> rows = jdbc.queryForList(
                    "select requirement_type, exam_requirement_type, promotion_requirement_type, min_grade "
                            + "from program_subject_prerequisite order by prerequisite_program_subject_id");
            assertThat(rows).extracting(row -> row.get("requirement_type"))
                    .containsExactly("APPROVED", "PASSED_COURSEWORK", "PASSED_COURSEWORK");
            assertThat(rows).extracting(row -> row.get("exam_requirement_type")).containsOnly("APPROVED");
            assertThat(rows).extracting(row -> row.get("promotion_requirement_type")).containsOnly("APPROVED");
            assertThat((BigDecimal) rows.get(0).get("min_grade")).isEqualByComparingTo("7");
            assertThat((BigDecimal) rows.get(1).get("min_grade")).isEqualByComparingTo("6");
            List<Map<String, Object>> history = jdbc.queryForList(
                    "select relation_kind, exam_requirement_type, promotion_requirement_type "
                            + "from program_subject_prerequisite_history order by id");
            assertThat(history.get(0)).containsEntry("exam_requirement_type", "APPROVED")
                    .containsEntry("promotion_requirement_type", "APPROVED");
            assertThat(history.get(1)).containsEntry("exam_requirement_type", null);
        }
    }

    @Test
    void givenMigratedSchema_whenPromotionRequiresLessThanCourse_thenTheDatabaseRejectsIt() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("741")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            jdbc.execute("alter table program_subject_prerequisite disable trigger all");

            assertThatThrownBy(() -> jdbc.update("insert into program_subject_prerequisite "
                    + "(program_subject_id, prerequisite_program_subject_id, requirement_type, promotion_requirement_type) "
                    + "values (1, 2, 'APPROVED', 'PASSED_COURSEWORK')")).isInstanceOf(DataIntegrityViolationException.class);
        }
    }
}
