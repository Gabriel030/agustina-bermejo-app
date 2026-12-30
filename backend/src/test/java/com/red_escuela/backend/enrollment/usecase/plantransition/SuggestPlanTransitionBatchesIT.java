package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.dto.CreateCurriculumPlanRequest;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.usecase.curriculumplan.CreateCurriculumPlanUseCase;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.dto.PlanTransitionSuggestionSummary;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.events.PlanTransitionBatchSuggestedEvent;
import com.red_escuela.backend.enrollment.plantransition.PlanTransitionBatchStatus;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.time.MutableClock;
import com.red_escuela.backend.testsupport.TestCurriculumPlans;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@RecordApplicationEvents
class SuggestPlanTransitionBatchesIT extends AbstractIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 3, 10);
    private static final int OUT_OF_TERM_ENTRY_YEAR = 2023;
    private static final int IN_TERM_ENTRY_YEAR = 2025;

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private SuggestPlanTransitionBatchesUseCase suggestPlanTransitionBatchesUseCase;
    @Autowired
    private CreateCurriculumPlanUseCase createCurriculumPlanUseCase;
    @Autowired
    private ApplicationEvents applicationEvents;

    private CycleTestFixtures fixtures;
    private Institution institution;
    private Program program;
    private Long fromPlanId;
    private Long toPlanId;
    private Long personId;

    @BeforeEach
    void seedProgramWithTwoResolutionsAndAClosedPeriod() {
        MutableClock.INSTANCE.setDate(TODAY);
        fixtures = new CycleTestFixtures(entityManager);
        institution = new Institution();
        institution.setName("Instituto de prueba");
        entityManager.persist(institution);
        program = fixtures.program();
        fixtures.subjectInPlanOf(program);
        entityManager.flush();
        CurriculumPlan fromPlan = TestCurriculumPlans.planOf(program);
        entityManager.flush();
        fromPlanId = fromPlan.getId();
        toPlanId = createCurriculumPlanUseCase.createDraftVersion(program.getId(), new CreateCurriculumPlanRequest(
                "Resolución nueva", TODAY.plusMonths(6), null, null, null, fromPlanId)).id();
        entityManager.flush();
        personId = fixtures.person().getId();
        closePeriodOn(TODAY.minusDays(3));
    }

    @Test
    void givenOutOfTermStudentAndPublishedMapping_whenAPeriodClosed_thenCreatesSuggestedPreviewBatchRecommendingApply() {
        ProgramEnrollment outOfTerm = enrollStudentEnteringIn(OUT_OF_TERM_ENTRY_YEAR);
        publishMapping();

        PlanTransitionSuggestionSummary summary = suggestPlanTransitionBatchesUseCase.suggestPlanTransitionBatches();

        assertThat(summary.created()).isEqualTo(1);
        Map<String, Object> batch = onlyBatch();
        assertThat(batch.get("status")).isEqualTo(PlanTransitionBatchStatus.PREVIEWED.name());
        Long batchId = (Long) batch.get("id");
        assertThat(recommendationOf(batchId, outOfTerm)).isEqualTo("APPLY");
        assertThat(applicationEvents.stream(PlanTransitionBatchSuggestedEvent.class))
                .singleElement().satisfies(event -> {
                    assertThat(event.batchId()).isEqualTo(batchId);
                    assertThat(event.outOfTermStudents()).isEqualTo(1);
                });
    }

    @Test
    void givenInTermStudentBesidesAnOutOfTermOne_whenSuggesting_thenInTermStudentIsNeverRecommendedAndKeepsHisPlan() {
        ProgramEnrollment inTerm = enrollStudentEnteringIn(IN_TERM_ENTRY_YEAR);
        enrollStudentEnteringIn(OUT_OF_TERM_ENTRY_YEAR);
        publishMapping();

        suggestPlanTransitionBatchesUseCase.suggestPlanTransitionBatches();

        Long batchId = (Long) onlyBatch().get("id");
        assertThat(recommendationOf(batchId, inTerm)).isEqualTo("EXCLUDE");
        assertThat(recommendedToApplyCount(batchId)).isEqualTo(1);
    }

    @Test
    void givenOnlyInTermStudents_whenSuggesting_thenNoBatchAndNoNotice() {
        enrollStudentEnteringIn(IN_TERM_ENTRY_YEAR);
        publishMapping();

        PlanTransitionSuggestionSummary summary = suggestPlanTransitionBatchesUseCase.suggestPlanTransitionBatches();

        assertThat(summary.withoutCandidates()).isEqualTo(1);
        assertThat(batchCount()).isZero();
        assertThat(applicationEvents.stream(PlanTransitionBatchSuggestedEvent.class)).isEmpty();
    }

    @Test
    void givenMappingStillDraft_whenSuggesting_thenNoBatch() {
        enrollStudentEnteringIn(OUT_OF_TERM_ENTRY_YEAR);

        suggestPlanTransitionBatchesUseCase.suggestPlanTransitionBatches();

        assertThat(batchCount()).isZero();
    }

    @Test
    void givenMappingSubmittedButNotPublished_whenSuggesting_thenNoBatch() {
        enrollStudentEnteringIn(OUT_OF_TERM_ENTRY_YEAR);
        jdbc.update("update curriculum_plan_mapping set status = 'SUBMITTED', submitted_by_id = ?, submitted_at = now() "
                + "where from_plan_id = ? and to_plan_id = ?", personId, fromPlanId, toPlanId);

        suggestPlanTransitionBatchesUseCase.suggestPlanTransitionBatches();

        assertThat(batchCount()).isZero();
    }

    @Test
    void givenNoPeriodClosedRecently_whenSuggesting_thenNothingRuns() {
        enrollStudentEnteringIn(OUT_OF_TERM_ENTRY_YEAR);
        publishMapping();
        MutableClock.INSTANCE.setDate(TODAY.plusDays(30));

        PlanTransitionSuggestionSummary summary = suggestPlanTransitionBatchesUseCase.suggestPlanTransitionBatches();

        assertThat(summary).isEqualTo(PlanTransitionSuggestionSummary.none());
        assertThat(batchCount()).isZero();
    }

    @Test
    void givenSuggestedBatchAlreadyOpen_whenSuggestingAgain_thenRecalculatesWithoutDuplicatingOrRenotifying() {
        enrollStudentEnteringIn(OUT_OF_TERM_ENTRY_YEAR);
        publishMapping();
        suggestPlanTransitionBatchesUseCase.suggestPlanTransitionBatches();

        PlanTransitionSuggestionSummary second = suggestPlanTransitionBatchesUseCase.suggestPlanTransitionBatches();

        assertThat(second.recalculated()).isEqualTo(1);
        assertThat(second.created()).isZero();
        assertThat(batchCount()).isEqualTo(1);
        assertThat(applicationEvents.stream(PlanTransitionBatchSuggestedEvent.class)).hasSize(1);
    }

    @Test
    void givenSuggestedBatchAlreadyOpen_whenAnotherStudentFallsOutOfTerm_thenBatchIsRecalculatedAndNoticeIsRepeated() {
        enrollStudentEnteringIn(OUT_OF_TERM_ENTRY_YEAR);
        publishMapping();
        suggestPlanTransitionBatchesUseCase.suggestPlanTransitionBatches();
        ProgramEnrollment newlyOutOfTerm = enrollStudentEnteringIn(OUT_OF_TERM_ENTRY_YEAR);

        suggestPlanTransitionBatchesUseCase.suggestPlanTransitionBatches();

        Long batchId = (Long) onlyBatch().get("id");
        assertThat(recommendationOf(batchId, newlyOutOfTerm)).isEqualTo("APPLY");
        assertThat(recommendedToApplyCount(batchId)).isEqualTo(2);
        assertThat(applicationEvents.stream(PlanTransitionBatchSuggestedEvent.class))
                .extracting(PlanTransitionBatchSuggestedEvent::outOfTermStudents).containsExactly(1L, 2L);
    }

    @Test
    void givenBatchUnderReview_whenSuggesting_thenLeavesItUntouchedAndCreatesNothingElse() {
        enrollStudentEnteringIn(OUT_OF_TERM_ENTRY_YEAR);
        publishMapping();
        suggestPlanTransitionBatchesUseCase.suggestPlanTransitionBatches();
        jdbc.update("update plan_transition_batch set status = 'IN_REVIEW'");

        PlanTransitionSuggestionSummary summary = suggestPlanTransitionBatchesUseCase.suggestPlanTransitionBatches();

        assertThat(summary.skippedInProgress()).isEqualTo(1);
        assertThat(batchCount()).isEqualTo(1);
        assertThat(onlyBatch().get("status")).isEqualTo("IN_REVIEW");
    }

    @Test
    void givenSuggestionRuns_whenItFinishes_thenNoStudentChangedPlan() {
        ProgramEnrollment outOfTerm = enrollStudentEnteringIn(OUT_OF_TERM_ENTRY_YEAR);
        ProgramEnrollment inTerm = enrollStudentEnteringIn(IN_TERM_ENTRY_YEAR);
        publishMapping();

        suggestPlanTransitionBatchesUseCase.suggestPlanTransitionBatches();
        suggestPlanTransitionBatchesUseCase.suggestPlanTransitionBatches();

        assertThat(planIdOf(outOfTerm)).isEqualTo(fromPlanId);
        assertThat(planIdOf(inTerm)).isEqualTo(fromPlanId);
    }

    private ProgramEnrollment enrollStudentEnteringIn(int entryYear) {
        Student student = new Student();
        student.setPerson(fixtures.person());
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        ProgramEnrollment enrollment = new ProgramEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgram(program);
        enrollment.setPlan(entityManager.getReference(CurriculumPlan.class, fromPlanId));
        enrollment.setEntryYear(entryYear);
        enrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
        enrollment.setEnrollmentDate(LocalDateTime.of(entryYear, 3, 1, 0, 0));
        entityManager.persist(enrollment);
        entityManager.flush();
        return enrollment;
    }

    private void closePeriodOn(LocalDate endDate) {
        Term term = fixtures.term(TODAY.getYear());
        term.setStartDate(endDate.minusMonths(4).atStartOfDay());
        term.setEndDate(endDate.atTime(23, 59));
        entityManager.flush();
    }

    private void publishMapping() {
        jdbc.update("update curriculum_plan_mapping set status = 'PUBLISHED', published_by_id = ?, published_at = now() "
                + "where from_plan_id = ? and to_plan_id = ?", personId, fromPlanId, toPlanId);
    }

    private Map<String, Object> onlyBatch() {
        List<Map<String, Object>> batches = jdbc.queryForList("select id, status from plan_transition_batch");
        assertThat(batches).hasSize(1);
        return batches.getFirst();
    }

    private long batchCount() {
        return jdbc.queryForObject("select count(*) from plan_transition_batch", Long.class);
    }

    private String recommendationOf(Long batchId, ProgramEnrollment enrollment) {
        return jdbc.queryForObject("select recommendation from plan_transition_candidate where batch_id = ? "
                + "and program_enrollment_id = ?", String.class, batchId, enrollment.getId());
    }

    private long recommendedToApplyCount(Long batchId) {
        return jdbc.queryForObject("select count(*) from plan_transition_candidate where batch_id = ? "
                + "and recommendation = 'APPLY'", Long.class, batchId);
    }

    private Long planIdOf(ProgramEnrollment enrollment) {
        return jdbc.queryForObject("select plan_id from program_enrollment where id = ?", Long.class, enrollment.getId());
    }
}
