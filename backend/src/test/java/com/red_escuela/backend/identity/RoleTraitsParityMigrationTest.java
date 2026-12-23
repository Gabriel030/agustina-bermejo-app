package com.red_escuela.backend.identity;

import com.red_escuela.backend.enrollment.policy.ProspectAssigneePolicy;
import com.red_escuela.backend.identity.policy.StaffVisibilityPolicy;
import com.red_escuela.backend.identity.specialist.StaffRoleAssignmentPolicy;
import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("migration")
class RoleTraitsParityMigrationTest {

    private static final List<String> ROLE_NAMES = List.of(
            "DIRECTOR", "SUBDIRECTOR", "ADMINISTRATIVO", "PRECEPTOR", "DOCENTE", "ALUMNO", "PLATFORM_ADMIN");

    private static MigrationTestDatabase dataSource;
    private static JdbcTemplate jdbc;

    @BeforeAll
    static void migrateToTheRoleModel() {
        dataSource = MigrationTestDatabase.migratedTo("690");
        jdbc = new JdbcTemplate(dataSource);
    }

    @AfterAll
    static void dropDatabase() {
        dataSource.close();
    }

    @Test
    void givenSeededRoles_whenReadingTheCatalog_thenExactlyTheSevenCurrentRolesExist() {
        assertThat(namesWhere("true")).containsExactlyInAnyOrderElementsOf(ROLE_NAMES);
    }

    @Test
    void givenSeededRoles_whenReadingStaff_thenItMatchesTheStaffRolesOfTheSegmentStrategy() {
        Set<String> segmentStrategyRoles = staticSet("com.red_escuela.backend.notification.broadcast.audience.specialist.StaffRoleSegmentStrategy", "STAFF_ROLES");

        assertThat(namesWhere("staff")).isEqualTo(segmentStrategyRoles);
    }

    @Test
    void givenSeededRoles_whenReadingStaff_thenItIsTheAssignmentPolicyStaffRolesPlusDirector() {
        Set<String> expected = new HashSet<>(StaffRoleAssignmentPolicy.STAFF_ROLES);
        expected.add("DIRECTOR");

        assertThat(namesWhere("staff")).isEqualTo(expected);
    }

    @Test
    void givenSeededRoles_whenReadingTeaches_thenItIsTheTeacherRoleOfTheStaffTransactions() {
        String teacherRole = (String) ReflectionTestUtils.getField(classNamed("com.red_escuela.backend.identity.service.ChangeStaffRoleTransaction"), "TEACHER_ROLE");

        assertThat(namesWhere("teaches")).containsExactly(teacherRole);
    }

    @Test
    void givenSeededRoles_whenReadingAdmitsPreceptorAssignment_thenItIsThePreceptorRoleOfTheAssignmentTransactions() {
        String assignRole = (String) ReflectionTestUtils.getField(classNamed("com.red_escuela.backend.identity.service.AssignPreceptorTransaction"), "PRECEPTOR_ROLE");
        String coverageRole = (String) ReflectionTestUtils.getField(classNamed("com.red_escuela.backend.identity.service.CreatePreceptorCoverageTransaction"), "PRECEPTOR_ROLE");

        assertThat(namesWhere("admits_preceptor_assignment")).containsExactly(assignRole);
        assertThat(coverageRole).isEqualTo(assignRole);
    }

    @Test
    void givenSeededRoles_whenReadingAssignableAsOwner_thenItMatchesTheProspectAssigneePolicyForEveryRole() {
        Set<String> assignableByPolicy = ROLE_NAMES.stream()
                .filter(roleName -> ProspectAssigneePolicy.canBeAssigned(List.of(roleName)))
                .collect(Collectors.toSet());

        assertThat(namesWhere("assignable_as_owner")).isEqualTo(assignableByPolicy);
    }

    @Test
    void givenSeededRoles_whenReadingAssignableAsOwner_thenItMatchesTheEligibleRolesOfTheCollectionCaseKeeper() {
        Set<String> collectionRoles = staticSet("com.red_escuela.backend.crm.collection.specialist.CollectionCaseKeeper", "ELIGIBLE_ROLES");

        assertThat(namesWhere("assignable_as_owner")).isEqualTo(collectionRoles);
    }

    @Test
    void givenSeededRoles_whenReadingRoleManages_thenEachActorTargetsExactlyTheRolesTheVisibilityPolicyShows() {
        Map<String, Set<String>> seeded = managesBySeededActor();

        Map<String, Set<String>> visibleByPolicy = new TreeMap<>();
        for (String actorName : ROLE_NAMES) {
            Set<String> visible = StaffVisibilityPolicy.visibleRoles(List.of(actorName));
            if (!visible.isEmpty()) {
                visibleByPolicy.put(actorName, visible);
            }
        }
        assertThat(seeded).isEqualTo(visibleByPolicy);
    }

@Test
void givenSeededRoles_whenReadingRoleManages_thenEveryCreatableRoleOfTheAssignmentPolicyIsIncluded() {
    Map<String, Set<String>> seeded = managesBySeededActor();
    Map<String, Set<String>> creatable = creatableRolesByActor();

    creatable.forEach((actorName, targetNames) -> assertThat(seeded.get(actorName)).containsAll(targetNames));
}

    private Set<String> namesWhere(String condition) {
        return new HashSet<>(jdbc.queryForList("select name from role where " + condition, String.class));
    }

    private Map<String, Set<String>> managesBySeededActor() {
        Map<String, Set<String>> manages = new TreeMap<>();
        jdbc.query("""
                select actor.name as actor_name, target.name as target_name
                from role_manages
                join role actor on actor.id = role_manages.actor_role_id
                join role target on target.id = role_manages.target_role_id""", resultSet -> {
            manages.computeIfAbsent(resultSet.getString("actor_name"), key -> new HashSet<>()).add(resultSet.getString("target_name"));
        });
        return manages;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Set<String>> creatableRolesByActor() {
        return (Map<String, Set<String>>) ReflectionTestUtils.getField(StaffRoleAssignmentPolicy.class, "CREATABLE_ROLES_BY_ROLE");
    }

    @SuppressWarnings("unchecked")
    private Set<String> staticSet(String className, String fieldName) {
        return (Set<String>) ReflectionTestUtils.getField(classNamed(className), fieldName);
    }

    private Class<?> classNamed(String className) {
        try {
            return Class.forName(className);
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException(className, exception);
        }
    }
}
