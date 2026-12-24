package com.red_escuela.backend.identity;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("migration")
class RoleManagesCanAssignMigrationTest {

    private static MigrationTestDatabase dataSource;
    private static JdbcTemplate jdbc;

    @BeforeAll
    static void migrate() {
        dataSource = MigrationTestDatabase.migratedTo("701");
        jdbc = new JdbcTemplate(dataSource);
    }

    @AfterAll
    static void dropDatabase() {
        dataSource.close();
    }

    @Test
    void givenSeededRoleManages_whenReadingCanAssign_thenAssignablePairsAreTheOnesTheFixedAssignmentRuleAllowed() {
        Set<String> assignable = pairs("can_assign");

        assertThat(assignable).containsExactly(
                "ADMINISTRATIVO>DOCENTE",
                "ADMINISTRATIVO>PRECEPTOR",
                "DIRECTOR>ADMINISTRATIVO",
                "DIRECTOR>SUBDIRECTOR",
                "SUBDIRECTOR>DOCENTE",
                "SUBDIRECTOR>PRECEPTOR");
    }

    @Test
    void givenSeededRoleManages_whenReadingNotAssignable_thenOnlyDirectorOverTeachingStaffIsVisibleButNotAssignable() {
        Set<String> notAssignable = pairs("not can_assign");

        assertThat(notAssignable).containsExactly("DIRECTOR>DOCENTE", "DIRECTOR>PRECEPTOR");
    }

    private Set<String> pairs(String condition) {
        List<String> rows = jdbc.queryForList("""
                select actor.name || '>' || target.name
                from role_manages
                join role actor on actor.id = role_manages.actor_role_id
                join role target on target.id = role_manages.target_role_id
                where %s""".formatted(condition), String.class);
        return new TreeSet<>(rows);
    }
}
