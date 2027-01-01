package com.red_escuela.backend.academicstructure;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("migration")
class CoursePreceptorsMoveMigrationTest {

    @Test
    void courseAssignmentsMoveToEverySectionAndStayWhenTheCourseHasNone() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("785")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            seed(jdbc);

            Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target("788").load().migrate();

            assertThat(assignments(jdbc)).containsExactly(
                    "7:course:2", "7:section:100", "7:section:101", "8:section:100", "8:section:101");
        }
    }

    private List<String> assignments(JdbcTemplate jdbc) {
        return jdbc.queryForList("select person_id || case when course_id is null then ':section:' || course_section_id "
                + "else ':course:' || course_id end as target from preceptor_assignment order by target", String.class);
    }

    private void seed(JdbcTemplate jdbc) {
        for (String table : new String[]{"course_subject", "course_section", "preceptor_assignment"}) {
            jdbc.execute("alter table " + table + " disable trigger all");
        }
        jdbc.update("insert into course_subject (id, course_id, name) overriding system value "
                + "values (10, 1, 'First'), (11, 1, 'Second'), (20, 2, 'Empty')");
        jdbc.update("insert into course_section (id, name, course_subject_id, term_id) overriding system value "
                + "values (100, 'A', 10, 1), (101, 'B', 11, 1)");
        jdbc.update("insert into preceptor_assignment (person_id, course_id, created_by) values (7, 1, 1), (7, 2, 1), (8, 1, 1)");
        jdbc.update("insert into preceptor_assignment (person_id, course_section_id, created_by) values (8, 100, 1)");
    }
}
