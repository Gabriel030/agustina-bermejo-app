package com.red_escuela.backend.enrollment.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.graduation.entity.GraduationRequest;
import com.red_escuela.backend.graduation.entity.GraduationRequestStatus;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.MutableClock;
import com.red_escuela.backend.testsupport.SlowTest;
import com.red_escuela.backend.testsupport.TestCurriculumPlans;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SlowTest(reason = "Seeds two curriculum plans and eleven enrollments for every edge case before each transition batch flow")
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PlanTransitionBatchControllerTest extends AbstractIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 2, 15);
    private static final LocalDate EFFECTIVE_FROM = LocalDate.of(2025, 3, 1);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private CycleTestFixtures fixtures;
    private String administrativeToken;
    private String directorToken;
    private String preceptorToken;
    private Program program;
    private CurriculumPlan oldPlan;
    private CurriculumPlan newPlan;
    private Subject math;
    private Subject anatomy;
    private Subject biology;
    private Institution institution;
    private SubjectSection mathSection;
    private SubjectSection anatomySection;
    private final Map<String, ProgramEnrollment> students = new HashMap<>();
    private final Map<String, ProgramCohort> cohorts = new HashMap<>();

    @BeforeEach
    void seedTwoPlansAndStudentsInEveryEdgeCase() {
        MutableClock.INSTANCE.setDate(TODAY);
        fixtures = new CycleTestFixtures(entityManager);
        administrativeToken = tokenWithRole("ADMINISTRATIVO");
        directorToken = tokenWithRole("DIRECTOR");
        preceptorToken = tokenWithRole("PRECEPTOR");
        program = fixtures.program();
        oldPlan = TestCurriculumPlans.planOf(program);
        oldPlan.changeTotals(3, 20, null);
        newPlan = CurriculumPlan.draftVersionOf(program, oldPlan.getVersionNumber() + 1, "Plan 2025", EFFECTIVE_FROM,
                3, 20, null);
        entityManager.persist(newPlan);
        math = fixtures.subject();
        anatomy = fixtures.subject();
        biology = fixtures.subject();
        entry(oldPlan, math);
        entry(oldPlan, anatomy);
        entry(newPlan, math);
        entry(newPlan, biology);
        institution = new Institution();
        institution.setName("Instituto " + UUID.randomUUID());
        entityManager.persist(institution);
        Term coursingTerm = fixtures.term(2026);
        var cycle = fixtures.programCycle(program, coursingTerm, AcademicOfferingCycleStatus.APPROVED);
        mathSection = fixtures.section(math, coursingTerm, StatusType.ACTIVE, cycle);
        anatomySection = fixtures.section(anatomy, coursingTerm, StatusType.ACTIVE, cycle);
        seedStudents();
        entityManager.flush();
    }

    private void seedStudents() {
        students.put("overdue", enrollment(cohort(2022, 3, 1, CohortIntake.FIRST), null, ProgramEnrollmentStatus.ENROLLED));
        students.put("overduePaused", enrollment(cohort(2022, 3, 1, CohortIntake.FIRST), null, ProgramEnrollmentStatus.PAUSED));
        students.put("withinTerm", enrollment(cohort(2024, 3, 1, CohortIntake.FIRST), null, ProgramEnrollmentStatus.ENROLLED));
        students.put("dayBeforeEffective", enrollment(cohort(2025, 2, 28, CohortIntake.FIRST), null, ProgramEnrollmentStatus.ENROLLED));
        students.put("onEffectiveDate", enrollment(cohort(2025, 3, 1, CohortIntake.SECOND), null, ProgramEnrollmentStatus.ENROLLED));
        students.put("withdrawn", enrollment(cohort(2022, 3, 1, CohortIntake.FIRST), null, ProgramEnrollmentStatus.WITHDRAWN));
        students.put("completed", enrollment(cohort(2022, 3, 1, CohortIntake.FIRST), null, ProgramEnrollmentStatus.COMPLETED));
        students.put("graduating", enrollment(cohort(2022, 3, 1, CohortIntake.FIRST), null, ProgramEnrollmentStatus.ENROLLED));
        students.put("onlyFinalsLeft", enrollment(cohort(2022, 3, 1, CohortIntake.FIRST), null, ProgramEnrollmentStatus.ENROLLED));
        students.put("withoutCohortNorYear", enrollment(null, null, ProgramEnrollmentStatus.ENROLLED));
        students.put("importedWithYear", enrollment(null, 2022, ProgramEnrollmentStatus.ENROLLED));
        persistGraduationRequest(students.get("graduating"));
        coursework(students.get("onlyFinalsLeft"), mathSection, EnrollmentStatus.REGULAR);
        coursework(students.get("onlyFinalsLeft"), anatomySection, EnrollmentStatus.REGULAR);
    }

    @Test
    void transitionWithoutPublishedMappingIsRejected() throws Exception {
        mockMvc.perform(post("/plan-transition-batches").header("Authorization", administrativeToken)
                        .contentType(MediaType.APPLICATION_JSON).content(createBody()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PLAN_MAPPING_NOT_PUBLISHED"));
        assertThat(jdbcTemplate.queryForObject("select count(*) from plan_transition_batch", Integer.class)).isZero();
    }

    @Test
    void plansOfAnotherProgramOrNotConsecutiveAreRejected() throws Exception {
        publishMapping();

        mockMvc.perform(post("/plan-transition-batches").header("Authorization", administrativeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromPlanId\":" + newPlan.getId() + ",\"toPlanId\":" + oldPlan.getId() + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PLAN_TRANSITION_PLANS_MISMATCH"));
    }

    @Test
    void aTransitionFromAPlanToItselfIsRejected() throws Exception {
        mockMvc.perform(post("/plan-transition-batches").header("Authorization", administrativeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromPlanId\":" + oldPlan.getId() + ",\"toPlanId\":" + oldPlan.getId() + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PLAN_TRANSITION_PLANS_MISMATCH"));
    }

    @Test
    void preceptorCannotCreateBatch() throws Exception {
        publishMapping();

        mockMvc.perform(post("/plan-transition-batches").header("Authorization", preceptorToken)
                        .contentType(MediaType.APPLICATION_JSON).content(createBody()))
                .andExpect(status().isForbidden());
        assertThat(jdbcTemplate.queryForObject("select count(*) from plan_transition_batch", Integer.class)).isZero();
    }

    @Test
    void preceptorCannotGeneratePreviewNorReadTheBatch() throws Exception {
        long batchId = createBatch();

        mockMvc.perform(post("/plan-transition-batches/{id}/preview", batchId).header("Authorization", preceptorToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/plan-transition-batches/{id}", batchId).header("Authorization", preceptorToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void directorCanReadThePreviewButCannotGenerateIt() throws Exception {
        long batchId = createBatch();
        generatePreview(batchId);

        mockMvc.perform(get("/plan-transition-batches/{id}", batchId).header("Authorization", directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PREVIEWED"));
        mockMvc.perform(get("/plan-transition-batches/{id}/candidates", batchId).header("Authorization", directorToken))
                .andExpect(status().isOk());
    }

    @Test
    void withdrawnEnrollmentIsNotCandidate() throws Exception {
        long batchId = createBatch();
        generatePreview(batchId);

        assertThat(enrollmentIdsInBatch(batchId)).doesNotContain(idOf("withdrawn"), idOf("completed"));
    }

    @Test
    void enrollmentOfAnotherCohortStartingOnTheEffectiveDateIsNotAffectedButTheDayBeforeIs() throws Exception {
        long batchId = createBatch();
        generatePreview(batchId);

        assertThat(enrollmentIdsInBatch(batchId)).contains(idOf("dayBeforeEffective"))
                .doesNotContain(idOf("onEffectiveDate"));
    }

    @Test
    void anOverdueStudentWithoutGraduationRequestIsRecommendedToApply() throws Exception {
        long batchId = createBatch();
        generatePreview(batchId);

        JsonNode overdue = candidateOf(batchId, "overdue");
        assertThat(overdue.get("verdict").asText()).isEqualTo("CANDIDATE");
        assertThat(overdue.get("recommendation").asText()).isEqualTo("APPLY");
        assertThat(categoryCodes(overdue)).contains("FUERA_DE_PLAZO");
        assertThat(candidateOf(batchId, "overduePaused").get("recommendation").asText()).isEqualTo("APPLY");
    }

    @Test
    void aStudentWithinTermIsAffectedButOnlyRecommendedToStay() throws Exception {
        long batchId = createBatch();
        generatePreview(batchId);

        JsonNode withinTerm = candidateOf(batchId, "withinTerm");
        assertThat(withinTerm.get("recommendation").asText()).isEqualTo("EXCLUDE");
        assertThat(categoryCodes(withinTerm)).doesNotContain("FUERA_DE_PLAZO");
    }

    @Test
    void graduationRequestInProgressBlocksCandidate() throws Exception {
        long batchId = createBatch();
        generatePreview(batchId);

        JsonNode graduating = candidateOf(batchId, "graduating");
        assertThat(graduating.get("verdict").asText()).isEqualTo("BLOCKED");
        assertThat(graduating.get("principalCategory").get("code").asText()).isEqualTo("EGRESO_EN_TRAMITE");
        assertThat(graduating.get("recommendation").asText()).isEqualTo("POSTPONE");
    }

    @Test
    void aProtectedStudentWhoOnlyLacksFinalsIsNotCandidateToApply() throws Exception {
        long batchId = createBatch();
        generatePreview(batchId);

        JsonNode protectedStudent = candidateOf(batchId, "onlyFinalsLeft");
        assertThat(protectedStudent.get("verdict").asText()).isEqualTo("PROTECTED");
        assertThat(protectedStudent.get("recommendation").asText()).isEqualTo("EXCLUDE");
        assertThat(categoryCodes(protectedStudent)).contains("PROTEGIDO_FALTA_FINAL", "FUERA_DE_PLAZO");
    }

    @Test
    void missingCohortAndEntryYearIsMissingDataAndPostponed() throws Exception {
        long batchId = createBatch();
        generatePreview(batchId);

        JsonNode missing = candidateOf(batchId, "withoutCohortNorYear");
        assertThat(missing.get("verdict").asText()).isEqualTo("BLOCKED");
        assertThat(missing.get("principalCategory").get("code").asText()).isEqualTo("DATOS_FALTANTES");
        assertThat(missing.get("recommendation").asText()).isEqualTo("POSTPONE");
    }

    @Test
    void withoutCohortTheFirstOfMarchOfTheEntryYearIsUsed() throws Exception {
        long batchId = createBatch();
        generatePreview(batchId);

        JsonNode imported = candidateOf(batchId, "importedWithYear");
        JsonNode detail = candidateDetail(batchId, imported.get("id").asLong());
        assertThat(detail.get("cohortStart").asText()).isEqualTo("2022-03-01");
        assertThat(detail.get("expectedGraduationOn").asText()).isEqualTo("2025-02-28");
        assertThat(imported.get("recommendation").asText()).isEqualTo("APPLY");
    }

    @Test
    void previewCountsMatchCandidatesPerCategory() throws Exception {
        long batchId = createBatch();
        JsonNode batch = generatePreview(batchId);

        assertThat(batch.get("candidateCount").asLong()).isEqualTo(enrollmentIdsInBatch(batchId).size());
        for (JsonNode count : batch.get("countsByCategory")) {
            String category = count.get("category").get("code").asText();
            JsonNode filtered = json(mockMvc.perform(get("/plan-transition-batches/{id}/candidates", batchId)
                            .param("category", category).header("Authorization", directorToken))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
            assertThat(filtered.get("totalElements").asLong()).as(category).isEqualTo(count.get("total").asLong());
        }
        long principalTotal = 0;
        for (JsonNode count : batch.get("countsByPrincipalCategory")) {
            principalTotal += count.get("total").asLong();
        }
        assertThat(principalTotal).isEqualTo(batch.get("candidateCount").asLong());
        assertThat(batch.get("countsByCategory").size()).isGreaterThan(1);
    }

    @Test
    void candidatesCanBeFilteredByCohortEntryYearAndVerdictAndPaged() throws Exception {
        long batchId = createBatch();
        generatePreview(batchId);
        long cohortId = cohortIdOf("withinTerm");

        JsonNode byCohort = list(batchId, "cohortId", String.valueOf(cohortId));
        assertThat(byCohort.get("totalElements").asLong()).isEqualTo(1);
        assertThat(byCohort.get("items").get(0).get("programEnrollmentId").asLong()).isEqualTo(idOf("withinTerm"));
        JsonNode byYear = list(batchId, "entryYear", "2022");
        assertThat(ids(byYear)).contains(idOf("overdue"), idOf("importedWithYear")).doesNotContain(idOf("withinTerm"));
        JsonNode blocked = list(batchId, "verdict", "BLOCKED");
        assertThat(ids(blocked)).contains(idOf("graduating"), idOf("withoutCohortNorYear")).doesNotContain(idOf("overdue"));
        JsonNode firstPage = json(mockMvc.perform(get("/plan-transition-batches/{id}/candidates", batchId)
                        .param("size", "2").param("page", "0").header("Authorization", directorToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(firstPage.get("items").size()).isEqualTo(2);
        assertThat(firstPage.get("totalElements").asLong()).isGreaterThan(2);
    }

    @Test
    void candidateDetailExplainsWhatIsKeptWhatBecomesRequiredAndWhatStopsBeingRequired() throws Exception {
        long batchId = createBatch();
        generatePreview(batchId);

        JsonNode overdue = candidateOf(batchId, "overdue");
        JsonNode detail = candidateDetail(batchId, overdue.get("id").asLong());

        assertThat(detail.get("newlyRequired").toString()).contains(String.valueOf(biology.getId()));
        assertThat(detail.get("newlyRequired").get(0).get("stateLabel").asText()).isEqualTo("Nueva obligatoria");
        assertThat(detail.get("stillRequired").toString()).contains(String.valueOf(math.getId()));
        assertThat(detail.get("noLongerRequired").toString()).contains(String.valueOf(anatomy.getId()));
        assertThat(detail.get("candidate").get("categories").get(0).get("label").asText()).isNotBlank();
        assertThat(detail.get("factsHash").asText()).hasSize(64);
        assertThat(detail.get("subjectFacts").size()).isEqualTo(2);
    }

    @Test
    void previewWritesNothingOutsideBatchTables() throws Exception {
        long batchId = createBatch();
        String before = academicStateFingerprint();

        generatePreview(batchId);
        generatePreview(batchId);

        assertThat(academicStateFingerprint()).isEqualTo(before);
    }

    @Test
    void noPlanChangesWithoutAdminConfirmation() throws Exception {
        List<Long> plansBefore = planIdsOfEveryEnrollment();

        long batchId = createBatch();
        generatePreview(batchId);

        assertThat(planIdsOfEveryEnrollment()).isEqualTo(plansBefore);
        entityManager.clear();
        assertThat(entityManager.find(ProgramEnrollment.class, idOf("overdue")).getPlan().getId())
                .isEqualTo(oldPlan.getId());
    }

    @Test
    void recalculatingReplacesCandidatesKeepsTheHashAndAuditsEveryPreview() throws Exception {
        long batchId = createBatch();
        generatePreview(batchId);
        String hashBefore = factsHashOf(batchId, "overdue");
        int candidatesBefore = enrollmentIdsInBatch(batchId).size();

        generatePreview(batchId);

        assertThat(enrollmentIdsInBatch(batchId)).hasSize(candidatesBefore);
        assertThat(factsHashOf(batchId, "overdue")).isEqualTo(hashBefore);
        assertThat(jdbcTemplate.queryForObject("select count(*) from audit_log where action = "
                + "'PLAN_TRANSITION_BATCH_PREVIEWED' and entity_id = ?", Integer.class, batchId)).isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject("select count(*) from audit_log where action = "
                + "'PLAN_TRANSITION_BATCH_PREVIEWED' and entity_id = ? and actor_person_id is not null",
                Integer.class, batchId)).isEqualTo(2);
    }

    @Test
    void theFactsHashChangesWhenTheStudentSituationChanges() throws Exception {
        long batchId = createBatch();
        generatePreview(batchId);
        String hashBefore = factsHashOf(batchId, "overdue");

        coursework(students.get("overdue"), mathSection, EnrollmentStatus.APPROVED);
        entityManager.flush();
        generatePreview(batchId);

        assertThat(factsHashOf(batchId, "overdue")).isNotEqualTo(hashBefore);
    }

    @Test
    void aMissingBatchAnswersNotFound() throws Exception {
        mockMvc.perform(get("/plan-transition-batches/{id}", 987654321L).header("Authorization", directorToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void aDecisionAgainstTheRecommendationNeedsAReason() throws Exception {
        long batchId = previewedBatch();
        long overdue = candidateOf(batchId, "overdue").get("id").asLong();

        decide(batchId, "EXCLUDE", "  ", overdue).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PLAN_TRANSITION_DECISION_REASON_REQUIRED"));
        decide(batchId, "APPLY", null, overdue).andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedCount").value(1))
                .andExpect(jsonPath("$.batch.status").value("IN_REVIEW"));
        decide(batchId, "EXCLUDE", "Pide terminar con su plan", overdue).andExpect(status().isOk());

        assertThat(candidateOf(batchId, "overdue").get("decision").asText()).isEqualTo("EXCLUDE");
    }

    @Test
    void blockedCandidatesCannotBeDecidedToApply() throws Exception {
        long batchId = previewedBatch();

        for (String blocked : List.of("graduating", "withoutCohortNorYear")) {
            decide(batchId, "APPLY", "Lo pide", candidateOf(batchId, blocked).get("id").asLong())
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("PLAN_TRANSITION_CANDIDATE_BLOCKED"));
            assertThat(candidateOf(batchId, blocked).get("decision").asText()).isEqualTo("PENDING");
        }
    }

    @Test
    void decidingByCategoryReachesEveryCandidateOfItAndSkipsBlockedOnes() throws Exception {
        long batchId = previewedBatch();
        int overdue = ids(list(batchId, "category", "FUERA_DE_PLAZO")).size();
        int graduating = ids(list(batchId, "category", "EGRESO_EN_TRAMITE")).size();
        assertThat(overdue).isGreaterThan(1);
        assertThat(graduating).isPositive();

        decideCategory(batchId, "APPLY", "FUERA_DE_PLAZO")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedCount").value(overdue))
                .andExpect(jsonPath("$.skippedBlockedCount").value(0));
        decideCategory(batchId, "APPLY", "EGRESO_EN_TRAMITE")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedCount").value(0))
                .andExpect(jsonPath("$.skippedBlockedCount").value(graduating));
    }

    @Test
    void postponingIsAuditedPerStudent() throws Exception {
        long batchId = previewedBatch();
        long overdue = candidateOf(batchId, "overdue").get("id").asLong();
        long paused = candidateOf(batchId, "overduePaused").get("id").asLong();

        decide(batchId, "POSTPONE", "Espera la mesa", overdue, paused).andExpect(status().isOk());

        assertThat(auditCount("PLAN_TRANSITION_POSTPONED")).isEqualTo(2);
        assertThat(auditCount("PLAN_TRANSITION_BATCH_DECIDED")).isEqualTo(1);
    }

    @Test
    void aBatchWithPendingDecisionsOrWithoutPreviewCannotBeSubmitted() throws Exception {
        long draft = createBatch();
        perform(post("/plan-transition-batches/{id}/submit", draft), administrativeToken, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PLAN_TRANSITION_BATCH_NOT_PREVIEWED"));
        generatePreview(draft);
        decide(draft, "APPLY", null, candidateOf(draft, "overdue").get("id").asLong()).andExpect(status().isOk());

        perform(post("/plan-transition-batches/{id}/submit", draft), administrativeToken, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PLAN_TRANSITION_DECISIONS_PENDING"));
    }

    @Test
    void whoeverSubmittedTheBatchCannotApproveIt() throws Exception {
        long batchId = decidedBatch();
        perform(post("/plan-transition-batches/{id}/submit", batchId), directorToken, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.submittedById").isNumber())
                .andExpect(jsonPath("$.submittedAt").isNotEmpty());

        perform(post("/plan-transition-batches/{id}/approve", batchId), directorToken, null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PLAN_TRANSITION_NOT_SEGREGATED"));
        perform(post("/plan-transition-batches/{id}/approve", batchId), tokenWithRole("DIRECTOR"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.approvedById").isNumber());
        assertThat(auditCount("PLAN_TRANSITION_BATCH_SUBMITTED")).isEqualTo(1);
        assertThat(auditCount("PLAN_TRANSITION_BATCH_APPROVED")).isEqualTo(1);
    }

    @Test
    void onlyTheDirectorCanApproveOrReturnASubmittedBatch() throws Exception {
        long batchId = decidedBatch();
        perform(post("/plan-transition-batches/{id}/approve", batchId), directorToken, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PLAN_TRANSITION_BATCH_NOT_SUBMITTED"));
        submit(batchId);

        perform(post("/plan-transition-batches/{id}/approve", batchId), administrativeToken, null)
                .andExpect(status().isForbidden());
        perform(post("/plan-transition-batches/{id}/return", batchId), administrativeToken, "{\"notes\":\"x\"}")
                .andExpect(status().isForbidden());
        perform(post("/plan-transition-batches/{id}/return", batchId), directorToken, "{\"notes\":\"Revisar pausados\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_REVIEW"))
                .andExpect(jsonPath("$.returnedNotes").value("Revisar pausados"))
                .andExpect(jsonPath("$.submittedById").isEmpty());
        assertThat(auditCount("PLAN_TRANSITION_BATCH_RETURNED")).isEqualTo(1);
    }

    @Test
    void changingADecisionAfterSubmittingOrApprovingReturnsTheBatchToReview() throws Exception {
        long batchId = decidedBatch();
        long overdue = candidateOf(batchId, "overdue").get("id").asLong();
        submit(batchId);
        perform(post("/plan-transition-batches/{id}/approve", batchId), directorToken, null).andExpect(status().isOk());

        decide(batchId, "APPLY", null, overdue).andExpect(jsonPath("$.updatedCount").value(1))
                .andExpect(jsonPath("$.batch.status").value("IN_REVIEW"))
                .andExpect(jsonPath("$.batch.approvedById").isEmpty());
        submit(batchId);
        decide(batchId, "APPLY", null, overdue).andExpect(jsonPath("$.updatedCount").value(0))
                .andExpect(jsonPath("$.batch.status").value("SUBMITTED"));
        decide(batchId, "POSTPONE", "Cambió de idea", overdue)
                .andExpect(jsonPath("$.batch.status").value("IN_REVIEW"))
                .andExpect(jsonPath("$.batch.submittedById").isEmpty());
    }

    @Test
    void recalculatingKeepsDecisionsOfUnchangedFactsAndResetsTheOthers() throws Exception {
        long batchId = previewedBatch();
        decide(batchId, "APPLY", null, candidateOf(batchId, "overdue").get("id").asLong()).andExpect(status().isOk());
        decide(batchId, "POSTPONE", "Espera", candidateOf(batchId, "overduePaused").get("id").asLong())
                .andExpect(status().isOk());
        persistGraduationRequest(students.get("overdue"));
        entityManager.flush();

        perform(post("/plan-transition-batches/{id}/preview", batchId), administrativeToken, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_REVIEW"));

        assertThat(candidateOf(batchId, "overdue").get("decision").asText()).isEqualTo("PENDING");
        assertThat(candidateOf(batchId, "overduePaused").get("decision").asText()).isEqualTo("POSTPONE");
        assertThat(jdbcTemplate.queryForObject("select count(*) from plan_transition_candidate "
                + "where batch_id = ? and decision_reason = 'Espera' and decided_by_id is not null and decided_at is not null",
                Integer.class, batchId)).isEqualTo(1);
    }

    private long previewedBatch() throws Exception {
        long batchId = createBatch();
        generatePreview(batchId);
        return batchId;
    }

    private long decidedBatch() throws Exception {
        long batchId = previewedBatch();
        for (String recommendation : List.of("APPLY", "POSTPONE", "EXCLUDE")) {
            List<Long> candidateIds = jdbcTemplate.queryForList(
                    "select id from plan_transition_candidate where batch_id = ? and recommendation = ?",
                    Long.class, batchId, recommendation);
            if (recommendation.equals("APPLY")) {
                decide(batchId, "POSTPONE", "Espera", candidateIds.toArray(Long[]::new)).andExpect(status().isOk());
            } else {
                decide(batchId, recommendation, null, candidateIds.toArray(Long[]::new)).andExpect(status().isOk());
            }
        }
        return batchId;
    }

    private void submit(long batchId) throws Exception {
        perform(post("/plan-transition-batches/{id}/submit", batchId), administrativeToken, null)
                .andExpect(status().isOk());
    }

    private ResultActions decide(long batchId, String decision, String reason, Long... candidateIds) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("decision", decision);
        body.put("reason", reason);
        body.put("candidateIds", List.of(candidateIds));
        return perform(put("/plan-transition-batches/{id}/decisions", batchId), administrativeToken,
                objectMapper.writeValueAsString(body));
    }

    private ResultActions decideCategory(long batchId, String decision, String category) throws Exception {
        return perform(put("/plan-transition-batches/{id}/decisions", batchId), administrativeToken,
                objectMapper.writeValueAsString(Map.of("decision", decision, "category", category,
                        "reason", "Fuera de plazo")));
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        request.header("Authorization", token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    private int auditCount(String action) {
        entityManager.flush();
        return jdbcTemplate.queryForObject("select count(*) from audit_log where action = ?", Integer.class, action);
    }

    private long createBatch() throws Exception {
        publishMapping();
        String response = mockMvc.perform(post("/plan-transition-batches").header("Authorization", administrativeToken)
                        .contentType(MediaType.APPLICATION_JSON).content(createBody()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        return json(response).get("id").asLong();
    }

    private JsonNode generatePreview(long batchId) throws Exception {
        String response = mockMvc.perform(post("/plan-transition-batches/{id}/preview", batchId)
                        .header("Authorization", administrativeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PREVIEWED"))
                .andReturn().getResponse().getContentAsString();
        return json(response);
    }

    private void publishMapping() throws Exception {
        String draft = mockMvc.perform(post("/curriculum-plans/{id}/mappings", newPlan.getId())
                        .header("Authorization", administrativeToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromPlanId\":" + oldPlan.getId() + "}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long mappingId = json(draft).get("id").asLong();
        String rows = "{\"items\":["
                + "{\"fromSubjectId\":" + math.getId() + ",\"toSubjectId\":" + math.getId()
                + ",\"kind\":\"SAME\",\"proposed\":false,\"carryRegularity\":true},"
                + "{\"fromSubjectId\":" + anatomy.getId() + ",\"toSubjectId\":" + biology.getId()
                + ",\"kind\":\"REPLACED\",\"proposed\":false,\"approvalTransfer\":true,\"carryRegularity\":false}]}";
        mockMvc.perform(put("/curriculum-plan-mappings/{id}/items", mappingId)
                        .header("Authorization", administrativeToken).contentType(MediaType.APPLICATION_JSON)
                        .content(rows))
                .andExpect(status().isOk());
        mockMvc.perform(post("/curriculum-plan-mappings/{id}/submit", mappingId)
                        .header("Authorization", administrativeToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/curriculum-plan-mappings/{id}/publish", mappingId)
                        .header("Authorization", directorToken))
                .andExpect(status().isOk());
    }

    private String createBody() {
        return "{\"fromPlanId\":" + oldPlan.getId() + ",\"toPlanId\":" + newPlan.getId() + "}";
    }

    private JsonNode list(long batchId, String parameter, String value) throws Exception {
        return json(mockMvc.perform(get("/plan-transition-batches/{id}/candidates", batchId)
                        .param(parameter, value).param("size", "100").header("Authorization", directorToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private List<Long> ids(JsonNode page) {
        List<Long> ids = new java.util.ArrayList<>();
        page.get("items").forEach(item -> ids.add(item.get("programEnrollmentId").asLong()));
        return ids;
    }

    private List<Long> enrollmentIdsInBatch(long batchId) {
        return jdbcTemplate.queryForList("select program_enrollment_id from plan_transition_candidate where batch_id = ?",
                Long.class, batchId);
    }

    private JsonNode candidateOf(long batchId, String studentKey) throws Exception {
        JsonNode page = json(mockMvc.perform(get("/plan-transition-batches/{id}/candidates", batchId)
                        .param("size", "100").header("Authorization", directorToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        for (JsonNode item : page.get("items")) {
            if (item.get("programEnrollmentId").asLong() == idOf(studentKey)) {
                return item;
            }
        }
        throw new AssertionError("El alumno " + studentKey + " no está en el lote");
    }

    private JsonNode candidateDetail(long batchId, long candidateId) throws Exception {
        String body = mockMvc.perform(get("/plan-transition-batches/{id}/candidates/{candidateId}", batchId, candidateId)
                        .header("Authorization", directorToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json(body);
    }

    private String factsHashOf(long batchId, String studentKey) throws Exception {
        JsonNode candidate = candidateOf(batchId, studentKey);
        return candidateDetail(batchId, candidate.get("id").asLong()).get("factsHash").asText();
    }

    private List<String> categoryCodes(JsonNode candidate) {
        List<String> codes = new java.util.ArrayList<>();
        candidate.get("categories").forEach(category -> codes.add(category.get("code").asText()));
        return codes;
    }

    private JsonNode json(String body) {
        return objectMapper.readTree(body);
    }

    private long idOf(String studentKey) {
        return students.get(studentKey).getId();
    }

    private long cohortIdOf(String studentKey) {
        return students.get(studentKey).getProgramCohort().getId();
    }

    private List<Long> planIdsOfEveryEnrollment() {
        return jdbcTemplate.queryForList("select plan_id from program_enrollment order by id", Long.class);
    }

    private String academicStateFingerprint() {
        String enrollments = jdbcTemplate.queryForList("select id || ':' || plan_id || ':' || status || ':' || coalesce(version, 0) "
                + "from program_enrollment order by id", String.class).toString();
        String coursework = jdbcTemplate.queryForList("select id || ':' || status || ':' || coalesce(version, 0) "
                + "from subject_section_enrollment order by id", String.class).toString();
        String requests = jdbcTemplate.queryForList("select id || ':' || status from graduation_request order by id",
                String.class).toString();
        Integer mappings = jdbcTemplate.queryForObject("select count(*) from curriculum_plan_mapping", Integer.class);
        Integer equivalences = jdbcTemplate.queryForObject("select count(*) from subject_equivalence", Integer.class);
        return enrollments + coursework + requests + mappings + equivalences;
    }

    private void entry(CurriculumPlan plan, Subject subject) {
        ProgramSubject entry = new ProgramSubject();
        entry.setProgram(plan.getProgram());
        entry.setPlan(plan);
        entry.setSubject(subject);
        entry.setCredits(10);
        entry.setCurricularYear(1);
        entry.setStatus(StatusType.ACTIVE);
        entityManager.persist(entry);
    }

    private ProgramCohort cohort(int year, int month, int day, CohortIntake intake) {
        String key = year + "-" + month + "-" + day + "-" + intake;
        return cohorts.computeIfAbsent(key, ignored -> persistCohort(year, month, day, intake));
    }

    private ProgramCohort persistCohort(int year, int month, int day, CohortIntake intake) {
        Term term = fixtures.term(year);
        ProgramCohort cohort = new ProgramCohort();
        cohort.markOpened(LocalDateTime.of(2000, 1, 1, 0, 0));
        cohort.setProgramId(program.getId());
        cohort.setTermId(term.getId());
        cohort.setPlan(oldPlan);
        cohort.setIntake(intake);
        cohort.setAdmissionStart(LocalDate.of(year, month, day).minusDays(60));
        cohort.setAdmissionEnd(LocalDate.of(year, month, day).minusDays(10));
        cohort.setCursadaStart(LocalDate.of(year, month, day));
        cohort.setCreatedBy(fixtures.person());
        entityManager.persist(cohort);
        return cohort;
    }

    private ProgramEnrollment enrollment(ProgramCohort cohort, Integer entryYear, ProgramEnrollmentStatus status) {
        Student student = new Student();
        student.setPerson(fixtures.person());
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        ProgramEnrollment enrollment = new ProgramEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgram(program);
        enrollment.setPlan(oldPlan);
        enrollment.setProgramCohort(cohort);
        enrollment.setEntryYear(entryYear);
        enrollment.setStatus(status);
        enrollment.setEnrollmentDate(LocalDateTime.of(2022, 3, 1, 10, 0));
        if (status == ProgramEnrollmentStatus.WITHDRAWN) {
            enrollment.setWithdrawalEffectiveDate(LocalDate.of(2024, 6, 1));
        }
        if (status == ProgramEnrollmentStatus.COMPLETED) {
            enrollment.setCompletionDate(LocalDateTime.of(2025, 12, 1, 10, 0));
        }
        entityManager.persist(enrollment);
        return enrollment;
    }

    private void coursework(ProgramEnrollment programEnrollment, SubjectSection section, EnrollmentStatus status) {
        SubjectSectionEnrollment sectionEnrollment = new SubjectSectionEnrollment();
        sectionEnrollment.setStudent(programEnrollment.getStudent());
        sectionEnrollment.setProgramEnrollment(programEnrollment);
        sectionEnrollment.setSubjectSection(section);
        sectionEnrollment.setStatus(status);
        sectionEnrollment.setEnrolledAt(LocalDateTime.of(2026, 3, 10, 10, 0));
        sectionEnrollment.setAttemptNumber(1);
        entityManager.persist(sectionEnrollment);
    }

    private void persistGraduationRequest(ProgramEnrollment programEnrollment) {
        GraduationRequest request = new GraduationRequest();
        request.setProgramEnrollment(programEnrollment);
        request.setStatus(GraduationRequestStatus.REQUESTED);
        request.setRequestedAt(LocalDateTime.of(2027, 1, 10, 10, 0));
        entityManager.persist(request);
    }

    private Person person(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setUsername("transition-" + roleName.toLowerCase() + "-" + UUID.randomUUID());
        person.setEmail(person.getUsername() + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        return person;
    }

    private String tokenWithRole(String roleName) {
        Person person = person(roleName);
        entityManager.flush();
        return "Bearer " + jwtService.generateAccessToken(person);
    }
}
