package com.red_escuela.backend.demo;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

class DemoPlanTransitionSeedIT extends AbstractFullDemoSeedIT {

    @Autowired
    private DemoPlanTransitionSeedStep planTransitionSeedStep;

    private record Expectation(String recommendation, String verdict, Set<String> categories, Set<String> absentCategories) {
    }

    private static final Map<Integer, Expectation> EXPECTED_BY_SITUATION = Map.ofEntries(
            Map.entry(1, new Expectation("EXCLUDE", "CANDIDATE", Set.of("CON_MATERIAS_NUEVAS"), Set.of("FUERA_DE_PLAZO"))),
            Map.entry(3, new Expectation("APPLY", "CANDIDATE", Set.of("CON_MATERIAS_NUEVAS", "FUERA_DE_PLAZO"), Set.of())),
            Map.entry(4, new Expectation("APPLY", "CANDIDATE", Set.of("CON_APROBADAS_ELIMINADAS", "FUERA_DE_PLAZO"), Set.of())),
            Map.entry(5, new Expectation("APPLY", "CANDIDATE", Set.of("CON_REEMPLAZOS", "FUERA_DE_PLAZO"), Set.of())),
            Map.entry(6, new Expectation("EXCLUDE", "CANDIDATE", Set.of("CON_MATERIAS_NUEVAS"), Set.of("FUERA_DE_PLAZO"))),
            Map.entry(7, new Expectation("APPLY", "CANDIDATE", Set.of("CON_REGULAR_SIN_FINAL", "FUERA_DE_PLAZO"), Set.of())),
            Map.entry(8, new Expectation("APPLY", "CANDIDATE", Set.of("CON_MATERIAS_NUEVAS", "FUERA_DE_PLAZO"),
                    Set.of("CON_REGULAR_SIN_FINAL", "CON_CURSADA_EN_CURSO"))),
            Map.entry(9, new Expectation("EXCLUDE", "PROTECTED", Set.of("PROTEGIDO_FALTA_FINAL", "FUERA_DE_PLAZO"), Set.of())),
            Map.entry(10, new Expectation("POSTPONE", "CANDIDATE", Set.of("CON_CURSADA_EN_CURSO", "FUERA_DE_PLAZO"), Set.of())),
            Map.entry(11, new Expectation("POSTPONE", "BLOCKED", Set.of("EGRESO_EN_TRAMITE"), Set.of())),
            Map.entry(12, new Expectation("APPLY", "CANDIDATE", Set.of("REINGRESO", "FUERA_DE_PLAZO"), Set.of())));

    @Test
    void seedCreatesOneStudentPerSituationExceptTheOneOfS7() {
        List<String> usernames = jdbcTemplate.queryForList(
                "select username from person where username like 'pase.situacion%' order by username", String.class);

        assertThat(usernames).containsExactly("pase.situacion01", "pase.situacion03", "pase.situacion04",
                "pase.situacion05", "pase.situacion06", "pase.situacion07", "pase.situacion08", "pase.situacion09",
                "pase.situacion10", "pase.situacion11", "pase.situacion12");
    }

    @Test
    void previewPlacesEachSituationInItsExpectedCategoriesAndRecommendation() {
        long batchId = onlyBatchId();

        EXPECTED_BY_SITUATION.forEach((situation, expected) -> {
            Map<String, Object> candidate = candidateOf(batchId, situation);
            assertThat(candidate.get("recommendation")).as("recomendación de la situación %d", situation)
                    .isEqualTo(expected.recommendation());
            assertThat(candidate.get("verdict")).as("veredicto de la situación %d", situation).isEqualTo(expected.verdict());
            Set<String> categories = categoriesOf((Long) candidate.get("id"));
            assertThat(categories).as("categorías de la situación %d", situation).containsAll(expected.categories());
            expected.absentCategories().forEach(absent -> assertThat(categories)
                    .as("la situación %d no debe tener %s", situation, absent).doesNotContain(absent));
        });
    }

    @Test
    void onlyOutOfTermStudentsWithoutOpenWorkAreRecommendedToApply() {
        List<String> recommendedToApply = jdbcTemplate.queryForList("""
                select p.username from plan_transition_candidate c
                join program_enrollment e on e.id = c.program_enrollment_id
                join student s on s.id = e.student_id join person p on p.id = s.person_id
                where c.batch_id = ? and c.recommendation = 'APPLY' and p.username like 'pase.situacion%'
                order by p.username
                """, String.class, onlyBatchId());

        assertThat(recommendedToApply).containsExactly("pase.situacion03", "pase.situacion04", "pase.situacion05",
                "pase.situacion07", "pase.situacion08", "pase.situacion12");
    }

    @Test
    void seededStudentsKeepTheirCurrentPlan() {
        List<Long> planIds = jdbcTemplate.queryForList("""
                select distinct e.plan_id from program_enrollment e join student s on s.id = e.student_id
                join person p on p.id = s.person_id where p.username like 'pase.situacion%'
                """, Long.class);

        assertThat(planIds).hasSize(1).containsExactly(currentPlanId());
    }

    @Test
    void seedingAgainKeepsTheSameStudentsEnrollmentsCoursesAndPreview() {
        Map<String, Long> before = counts();

        planTransitionSeedStep.seed(DemoDataset.of(DemoDataset.FULL));

        assertThat(counts()).isEqualTo(before);
    }

    private Map<String, Long> counts() {
        long batchId = onlyBatchId();
        return Map.of(
                "students", count("select count(*) from person where username like 'pase.situacion%'"),
                "enrollments", count("select count(*) from program_enrollment e join student s on s.id = e.student_id "
                        + "join person p on p.id = s.person_id where p.username like 'pase.situacion%'"),
                "courses", count("select count(*) from subject_section_enrollment c join student s on s.id = c.student_id "
                        + "join person p on p.id = s.person_id where p.username like 'pase.situacion%'"),
                "graduationRequests", count("select count(*) from graduation_request"),
                "batches", count("select count(*) from plan_transition_batch"),
                "candidates", count("select count(*) from plan_transition_candidate where batch_id = " + batchId),
                "candidateCategories", count("select count(*) from plan_transition_candidate_category cc "
                        + "join plan_transition_candidate c on c.id = cc.candidate_id where c.batch_id = " + batchId));
    }

    private long count(String sql) {
        return jdbcTemplate.queryForObject(sql, Long.class);
    }

    private long onlyBatchId() {
        List<Long> batchIds = jdbcTemplate.queryForList("select id from plan_transition_batch", Long.class);
        assertThat(batchIds).hasSize(1);
        return batchIds.getFirst();
    }

    private long currentPlanId() {
        return jdbcTemplate.queryForObject("""
                select cp.id from curriculum_plan cp join academic_resolution ar on ar.id = cp.resolution_id
                where ar.number = '1010/22'
                """, Long.class);
    }

    private Map<String, Object> candidateOf(long batchId, int situation) {
        return jdbcTemplate.queryForMap("""
                select c.id, c.recommendation, c.verdict from plan_transition_candidate c
                join program_enrollment e on e.id = c.program_enrollment_id
                join student s on s.id = e.student_id join person p on p.id = s.person_id
                where c.batch_id = ? and p.username = ? and e.status = 'ENROLLED'
                """, batchId, DemoPlanTransitionStudentsSeeder.usernameOf(situation));
    }

    private Set<String> categoriesOf(long candidateId) {
        return jdbcTemplate.queryForList("select category from plan_transition_candidate_category where candidate_id = ?",
                String.class, candidateId).stream().collect(Collectors.toSet());
    }
}
