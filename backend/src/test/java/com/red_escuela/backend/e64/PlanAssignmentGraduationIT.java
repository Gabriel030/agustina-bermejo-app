package com.red_escuela.backend.e64;

import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.e34b.ReproductionFixture;
import com.red_escuela.backend.enrollment.policy.PendingAvailability;
import com.red_escuela.backend.enrollment.api.PendingCurriculumEvaluator;
import com.red_escuela.backend.enrollment.policy.PendingState;
import com.red_escuela.backend.enrollment.policy.PendingSubjectView;
import com.red_escuela.backend.enrollment.api.ProgramProgressReader;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.TestCurriculumPlans;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PlanAssignmentGraduationIT extends ReproductionFixture {

    @Autowired
    private ProgramProgressReader programProgressReader;

    @Autowired
    private PendingCurriculumEvaluator pendingCurriculumEvaluator;

    private Program program;
    private Subject algebra;
    private Subject geometry;
    private CurriculumPlan planTwo;
    private Term term;
    private Long planOneId;

    @BeforeEach
    void programWithPlanOneRequiringAlgebraAndPlanTwoRequiringAlgebraAndGeometry() {
        program = program(4);
        algebra = subject("Algebra");
        geometry = subject("Geometria");
        programSubject(program, algebra, 4, StatusType.ACTIVE);
        term = term(LocalDateTime.of(2026, 3, 1, 0, 0), LocalDateTime.of(2026, 7, 1, 0, 0));
        planOneId = TestCurriculumPlans.planOf(program).getId();
        TestCurriculumPlans.planOf(program).expire(LocalDate.of(2026, 7, 31), null);
        entityManager.flush();
        planTwo = CurriculumPlan.draftVersionOf(program, 2, "Plan 2", LocalDate.of(2026, 8, 1), 3, 10, null);
        planTwo.activate();
        entityManager.persist(planTwo);
        planTwoSubject(algebra, 4);
        planTwoSubject(geometry, 6);
        flushAndClear();
    }

    @Test
    void givenStudentNotMigrated_whenPlanTwoExists_thenEligibilityIsEvaluatedByPlanOne() {
        ProgramEnrollment enrollment = enrollmentApproving(algebra);

        assertThat(eligible(enrollment)).isTrue();
    }

    @Test
    void givenStudentMigratedToPlanTwo_whenOnlyAlgebraIsApproved_thenIsNotEligible() {
        ProgramEnrollment enrollment = enrollmentApproving(algebra);

        migrateToPlanTwo(enrollment);

        assertThat(eligible(enrollment)).isFalse();
    }

    @Test
    void givenStudentMigratedToPlanTwo_whenAllPlanTwoSubjectsAreApproved_thenIsEligible() {
        ProgramEnrollment enrollment = enrollmentApproving(algebra, geometry);

        migrateToPlanTwo(enrollment);

        assertThat(eligible(enrollment)).isTrue();
    }

    @Test
    void givenStudentNotMigrated_whenAllPlanTwoSubjectsAreApproved_thenStillEvaluatedByPlanOne() {
        ProgramEnrollment enrollment = enrollmentApproving(algebra, geometry);

        assertThat(eligible(enrollment)).isTrue();
        assertThat(programProgressReader.calculateProgress(enrollment.getId()).requiredCredits()).isEqualTo(4);
    }

    @Test
    void givenMigratedAndNotMigratedStudentsWithSameApprovals_whenEvaluated_thenEachUsesItsOwnPlan() {
        ProgramEnrollment migrated = enrollmentApproving(algebra);
        ProgramEnrollment notMigrated = enrollmentApproving(algebra);

        migrateToPlanTwo(migrated);

        assertThat(eligible(migrated)).isFalse();
        assertThat(eligible(notMigrated)).isTrue();
    }

    @Test
    void givenStudentMigratedBackToPlanOne_whenEvaluated_thenIsEvaluatedByPlanOneAgain() {
        ProgramEnrollment enrollment = enrollmentApproving(algebra);
        migrateToPlanTwo(enrollment);

        moveTo(enrollment, planOneId);

        assertThat(eligible(enrollment)).isTrue();
    }

    @Test
    void givenStudentNotMigrated_whenEvaluatedCurrent_thenPendingComesFromPlanOne() {
        ProgramEnrollment enrollment = enrollmentApproving();

        List<PendingSubjectView> pending = pendingCurriculumEvaluator.evaluateCurrent(enrollment.getId());

        assertThat(pending).containsExactly(
                PendingSubjectView.required(algebra.getId(), "Algebra", PendingState.REQUIRED, PendingAvailability.ENABLED));
    }

    @Test
    void givenStudentMigratedToPlanTwo_whenEvaluatedCurrent_thenPendingComesFromPlanTwo() {
        ProgramEnrollment enrollment = enrollmentApproving(algebra);
        migrateToPlanTwo(enrollment);

        List<PendingSubjectView> pending = pendingCurriculumEvaluator.evaluateCurrent(enrollment.getId());

        assertThat(pending).containsExactlyInAnyOrder(
                PendingSubjectView.settled(algebra.getId(), "Algebra", PendingState.APPROVED),
                PendingSubjectView.required(geometry.getId(), "Geometria", PendingState.REQUIRED, PendingAvailability.ENABLED));
    }

    @Test
    void givenStudentNotMigrated_whenSimulatedTowardsPlanTwo_thenAddedSubjectIsNewlyRequiredAndNothingIsPersisted() {
        ProgramEnrollment enrollment = enrollmentApproving(algebra);

        List<PendingSubjectView> pending = pendingCurriculumEvaluator.simulate(enrollment.getId(), planTwo.getId());

        assertThat(pending).containsExactlyInAnyOrder(
                PendingSubjectView.settled(algebra.getId(), "Algebra", PendingState.KEPT_APPROVED),
                PendingSubjectView.required(geometry.getId(), "Geometria", PendingState.NEWLY_REQUIRED,
                        PendingAvailability.ENABLED));
        assertThat(eligible(entityManager.find(ProgramEnrollment.class, enrollment.getId()))).isTrue();
    }

    private ProgramSubject planTwoSubject(Subject subject, int credits) {
        ProgramSubject programSubject = new ProgramSubject();
        programSubject.setProgram(program);
        programSubject.setPlan(planTwo);
        programSubject.setSubject(subject);
        programSubject.setCredits(credits);
        programSubject.setCurricularYear(1);
        programSubject.setStatus(StatusType.ACTIVE);
        entityManager.persist(programSubject);
        return programSubject;
    }

    private ProgramEnrollment enrollmentApproving(Subject... subjects) {
        ProgramEnrollment enrollment = programEnrollment(student(), program, ProgramEnrollmentStatus.ENROLLED);
        enrollment.setPlan(entityManager.find(CurriculumPlan.class, planOneId));
        for (Subject subject : subjects) {
            SubjectSectionEnrollment approved = sectionEnrollment(enrollment, section(subject, term), EnrollmentStatus.APPROVED);
            approved.setFinalScore(Grade.of(new BigDecimal("8.00")));
            approved.setFinalScoreDate(LocalDate.of(2026, 7, 1));
        }
        flushAndClear();
        return entityManager.find(ProgramEnrollment.class, enrollment.getId());
    }

    private void migrateToPlanTwo(ProgramEnrollment enrollment) {
        moveTo(enrollment, planTwo.getId());
    }

    private void moveTo(ProgramEnrollment enrollment, Long planId) {
        ProgramEnrollment managed = entityManager.find(ProgramEnrollment.class, enrollment.getId());
        managed.setPlan(entityManager.find(CurriculumPlan.class, planId));
        flushAndClear();
    }

    private boolean eligible(ProgramEnrollment enrollment) {
        return programProgressReader.calculateProgress(enrollment.getId()).eligibleToComplete();
    }
}
