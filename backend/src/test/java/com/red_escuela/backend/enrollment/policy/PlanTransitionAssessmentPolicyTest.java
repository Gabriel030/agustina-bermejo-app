package com.red_escuela.backend.enrollment.policy;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static com.red_escuela.backend.enrollment.policy.TransitionCategory.CON_APROBADAS_ELIMINADAS;
import static com.red_escuela.backend.enrollment.policy.TransitionCategory.CON_CURSADA_EN_CURSO;
import static com.red_escuela.backend.enrollment.policy.TransitionCategory.CON_FINAL_PENDIENTE_DE_MESA;
import static com.red_escuela.backend.enrollment.policy.TransitionCategory.CON_MATERIAS_NUEVAS;
import static com.red_escuela.backend.enrollment.policy.TransitionCategory.CON_REEMPLAZOS;
import static com.red_escuela.backend.enrollment.policy.TransitionCategory.CON_REGULAR_SIN_FINAL;
import static com.red_escuela.backend.enrollment.policy.TransitionCategory.DATOS_FALTANTES;
import static com.red_escuela.backend.enrollment.policy.TransitionCategory.EGRESO_EN_TRAMITE;
import static com.red_escuela.backend.enrollment.policy.TransitionCategory.FUERA_DE_PLAZO;
import static com.red_escuela.backend.enrollment.policy.TransitionCategory.PROTEGIDO_FALTA_FINAL;
import static com.red_escuela.backend.enrollment.policy.TransitionCategory.REINGRESO;
import static com.red_escuela.backend.enrollment.policy.TransitionCategory.SIN_CAMBIOS;
import static com.red_escuela.backend.enrollment.policy.TransitionCourseStatus.APPROVED;
import static com.red_escuela.backend.enrollment.policy.TransitionCourseStatus.ATTEMPTS_EXHAUSTED;
import static com.red_escuela.backend.enrollment.policy.TransitionCourseStatus.IN_PROGRESS;
import static com.red_escuela.backend.enrollment.policy.TransitionCourseStatus.NOT_STARTED;
import static com.red_escuela.backend.enrollment.policy.TransitionCourseStatus.REGULAR_FINAL_PENDING;
import static com.red_escuela.backend.enrollment.policy.TransitionCourseStatus.REGULARITY_EXPIRED;
import static org.assertj.core.api.Assertions.assertThat;

class PlanTransitionAssessmentPolicyTest {

    private static final LocalDate EFFECTIVE_FROM = LocalDate.of(2026, 3, 1);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 22);

    private final PlanTransitionAssessmentPolicy policy = new PlanTransitionAssessmentPolicy();

    @Test
    void givenWithdrawnEnrollment_whenAssessed_thenItIsExcludedWithoutCategories() {
        TransitionStudentFacts facts = base().standing(TransitionEnrollmentStanding.WITHDRAWN)
                .subjects(subject(NOT_STARTED)).build();

        TransitionAssessment assessment = policy.assess(facts);

        assertThat(assessment.verdict()).isEqualTo(TransitionVerdict.EXCLUDED);
        assertThat(assessment.categories()).isEmpty();
    }

    @Test
    void givenCompletedEnrollment_whenAssessed_thenItIsBlockedByGraduationInProgress() {
        TransitionStudentFacts facts = base().standing(TransitionEnrollmentStanding.COMPLETED)
                .subjects(subject(NOT_STARTED)).build();

        TransitionAssessment assessment = policy.assess(facts);

        assertThat(assessment.verdict()).isEqualTo(TransitionVerdict.BLOCKED);
        assertThat(assessment.categories()).containsExactly(EGRESO_EN_TRAMITE);
    }

    @Test
    void givenOpenGraduationRequest_whenAssessed_thenItIsBlockedByGraduationInProgress() {
        TransitionStudentFacts facts = base().graduationRequestOpen(true).subjects(subject(NOT_STARTED)).build();

        TransitionAssessment assessment = policy.assess(facts);

        assertThat(assessment.verdict()).isEqualTo(TransitionVerdict.BLOCKED);
        assertThat(assessment.categories()).containsExactly(EGRESO_EN_TRAMITE);
    }

    @Test
    void givenNoCohortStart_whenAssessed_thenItIsBlockedByMissingData() {
        TransitionStudentFacts facts = base().cohortStart(null).subjects(subject(NOT_STARTED)).build();

        TransitionAssessment assessment = policy.assess(facts);

        assertThat(assessment.verdict()).isEqualTo(TransitionVerdict.BLOCKED);
        assertThat(assessment.categories()).containsExactly(DATOS_FALTANTES);
    }

    @Test
    void givenCohortStartingOnTheEffectiveDate_whenAssessed_thenItIsExcludedBecauseItWasBornInTheNewPlan() {
        TransitionStudentFacts facts = base().cohortStart(EFFECTIVE_FROM).subjects(subject(NOT_STARTED)).build();

        assertThat(policy.assess(facts).verdict()).isEqualTo(TransitionVerdict.EXCLUDED);
    }

    @Test
    void givenCohortStartingAfterTheEffectiveDate_whenAssessed_thenItIsExcluded() {
        TransitionStudentFacts facts = base().cohortStart(EFFECTIVE_FROM.plusDays(1)).subjects(subject(NOT_STARTED)).build();

        assertThat(policy.assess(facts).verdict()).isEqualTo(TransitionVerdict.EXCLUDED);
    }

    @Test
    void givenCohortStartingTheDayBeforeTheEffectiveDate_whenAssessed_thenItIsACandidate() {
        TransitionStudentFacts facts = base().cohortStart(EFFECTIVE_FROM.minusDays(1)).subjects(subject(NOT_STARTED)).build();

        assertThat(policy.assess(facts).verdict()).isEqualTo(TransitionVerdict.CANDIDATE);
    }

    @Test
    void givenUncursedSubject_whenAssessed_thenItIsACandidateWithoutChanges() {
        TransitionStudentFacts facts = base().subjects(subject(NOT_STARTED), subject(APPROVED)).build();

        TransitionAssessment assessment = policy.assess(facts);

        assertThat(assessment.verdict()).isEqualTo(TransitionVerdict.CANDIDATE);
        assertThat(assessment.categories()).containsExactly(SIN_CAMBIOS);
    }

    @Test
    void givenOnlyFinalsPendingWithValidRegularity_whenAssessed_thenItIsProtected() {
        TransitionStudentFacts facts = base().subjects(subject(REGULAR_FINAL_PENDING), subject(APPROVED)).build();

        TransitionAssessment assessment = policy.assess(facts);

        assertThat(assessment.verdict()).isEqualTo(TransitionVerdict.PROTECTED);
        assertThat(assessment.categories()).containsExactly(PROTEGIDO_FALTA_FINAL);
    }

    @Test
    void givenFinalsPendingAndASubjectInProgress_whenAssessed_thenItIsProtected() {
        TransitionStudentFacts facts = base().subjects(subject(REGULAR_FINAL_PENDING), subject(IN_PROGRESS)).build();

        assertThat(policy.assess(facts).verdict()).isEqualTo(TransitionVerdict.PROTECTED);
    }

    @Test
    void givenExpiredRegularity_whenAssessed_thenItIsACandidate() {
        TransitionStudentFacts facts = base().subjects(subject(REGULARITY_EXPIRED), subject(APPROVED)).build();

        assertThat(policy.assess(facts).verdict()).isEqualTo(TransitionVerdict.CANDIDATE);
    }

    @Test
    void givenExhaustedFinalAttempts_whenAssessed_thenItIsACandidate() {
        TransitionStudentFacts facts = base().subjects(subject(ATTEMPTS_EXHAUSTED), subject(APPROVED)).build();

        assertThat(policy.assess(facts).verdict()).isEqualTo(TransitionVerdict.CANDIDATE);
    }

    @Test
    void givenEverySubjectApproved_whenAssessed_thenItIsExcluded() {
        TransitionStudentFacts facts = base().subjects(subject(APPROVED), subject(APPROVED)).build();

        assertThat(policy.assess(facts).verdict()).isEqualTo(TransitionVerdict.EXCLUDED);
    }

    @Test
    void givenNoSubjects_whenAssessed_thenItIsExcluded() {
        TransitionStudentFacts facts = base().subjects().build();

        assertThat(policy.assess(facts).verdict()).isEqualTo(TransitionVerdict.EXCLUDED);
    }

    @Test
    void givenCandidateWithASubjectInProgress_whenAssessed_thenItCarriesTheInProgressCategory() {
        TransitionStudentFacts facts = base().subjects(subject(NOT_STARTED), subject(IN_PROGRESS)).build();

        assertThat(policy.assess(facts).categories()).containsExactly(CON_CURSADA_EN_CURSO);
    }

    @Test
    void givenCandidateWithRegularSubjectWithoutFinal_whenAssessed_thenItCarriesTheRegularCategory() {
        TransitionStudentFacts facts = base().subjects(subject(NOT_STARTED), subject(REGULAR_FINAL_PENDING)).build();

        assertThat(policy.assess(facts).categories()).containsExactly(CON_REGULAR_SIN_FINAL);
    }

    @Test
    void givenCandidateWithAnOpenExamBoard_whenAssessed_thenItCarriesTheOpenBoardCategory() {
        TransitionStudentFacts facts = base()
                .subjects(subject(NOT_STARTED), new TransitionSubjectFact(9L, REGULAR_FINAL_PENDING, true)).build();

        assertThat(policy.assess(facts).categories()).contains(CON_FINAL_PENDIENTE_DE_MESA);
    }

    @Test
    void givenCandidateWithAnotherEnrollment_whenAssessed_thenItCarriesTheReentryCategory() {
        TransitionStudentFacts facts = base().hasOtherEnrollment(true).subjects(subject(NOT_STARTED)).build();

        assertThat(policy.assess(facts).categories()).containsExactlyInAnyOrder(REINGRESO, SIN_CAMBIOS);
    }

    @Test
    void givenCandidatePastItsExpectedGraduation_whenAssessed_thenItCarriesTheOverdueCategory() {
        TransitionStudentFacts facts = base().expectedGraduationOn(TODAY.minusDays(1)).subjects(subject(NOT_STARTED)).build();

        assertThat(policy.assess(facts).categories()).containsExactlyInAnyOrder(FUERA_DE_PLAZO, SIN_CAMBIOS);
    }

    @Test
    void givenCandidateWithoutExpectedGraduation_whenAssessed_thenItIsNeverOverdue() {
        TransitionStudentFacts facts = base().expectedGraduationOn(null).subjects(subject(NOT_STARTED)).build();

        assertThat(policy.assess(facts).categories()).doesNotContain(FUERA_DE_PLAZO);
    }

    @Test
    void givenCandidateExpectedToGraduateToday_whenAssessed_thenItIsNotYetOverdue() {
        TransitionStudentFacts facts = base().expectedGraduationOn(TODAY).subjects(subject(NOT_STARTED)).build();

        assertThat(policy.assess(facts).categories()).doesNotContain(FUERA_DE_PLAZO);
    }

    @Test
    void givenProtectedStudentPastItsExpectedGraduation_whenAssessed_thenItStaysProtectedAndOverdue() {
        TransitionStudentFacts facts = base().expectedGraduationOn(TODAY.minusDays(30))
                .subjects(subject(REGULAR_FINAL_PENDING)).build();

        TransitionAssessment assessment = policy.assess(facts);

        assertThat(assessment.verdict()).isEqualTo(TransitionVerdict.PROTECTED);
        assertThat(assessment.categories()).containsExactlyInAnyOrder(PROTEGIDO_FALTA_FINAL, FUERA_DE_PLAZO);
    }

    @Test
    void givenSimulationWithNewlyRequiredSubject_whenAssessed_thenItCarriesTheNewSubjectsCategoryInsteadOfNoChanges() {
        TransitionStudentFacts facts = base().subjects(subject(NOT_STARTED))
                .simulation(PendingSubjectView.required(7L, "Estadística", PendingState.NEWLY_REQUIRED, PendingAvailability.ENABLED))
                .build();

        assertThat(policy.assess(facts).categories()).containsExactly(CON_MATERIAS_NUEVAS);
    }

    @Test
    void givenSimulationWithTransferredSubject_whenAssessed_thenItCarriesTheReplacementsCategory() {
        TransitionStudentFacts facts = base().subjects(subject(NOT_STARTED))
                .simulation(PendingSubjectView.settled(7L, "Estadística", PendingState.TRANSFERRED)).build();

        assertThat(policy.assess(facts).categories()).containsExactly(CON_REEMPLAZOS);
    }

    @Test
    void givenSimulationWithApprovedSubjectOutOfPlan_whenAssessed_thenItCarriesTheRemovedApprovedCategory() {
        TransitionStudentFacts facts = base().subjects(subject(NOT_STARTED))
                .simulation(PendingSubjectView.settled(7L, "Latín", PendingState.KEPT_OUT_OF_PLAN)).build();

        assertThat(policy.assess(facts).categories()).containsExactly(CON_APROBADAS_ELIMINADAS);
    }

    @Test
    void givenSeveralCategories_whenPrincipalIsAsked_thenTheMostRestrictiveWins() {
        TransitionStudentFacts facts = base().subjects(subject(NOT_STARTED), subject(IN_PROGRESS))
                .simulation(PendingSubjectView.required(7L, "Estadística", PendingState.NEWLY_REQUIRED, PendingAvailability.ENABLED))
                .build();

        assertThat(policy.assess(facts).principal()).contains(CON_CURSADA_EN_CURSO);
    }

    @Test
    void givenExcludedStudent_whenPrincipalIsAsked_thenThereIsNone() {
        TransitionStudentFacts facts = base().standing(TransitionEnrollmentStanding.WITHDRAWN).build();

        assertThat(policy.assess(facts).principal()).isEmpty();
    }

    private static TransitionSubjectFact subject(TransitionCourseStatus status) {
        return new TransitionSubjectFact(1L, status, false);
    }

    private static FactsBuilder base() {
        return new FactsBuilder();
    }

    private static final class FactsBuilder {
        private TransitionEnrollmentStanding standing = TransitionEnrollmentStanding.ACTIVE;
        private boolean hasOtherEnrollment = false;
        private boolean graduationRequestOpen = false;
        private LocalDate cohortStart = LocalDate.of(2025, 3, 1);
        private LocalDate expectedGraduationOn = LocalDate.of(2028, 12, 1);
        private List<TransitionSubjectFact> subjects = List.of();
        private List<PendingSubjectView> simulation = List.of();

        FactsBuilder standing(TransitionEnrollmentStanding value) {
            this.standing = value;
            return this;
        }

        FactsBuilder hasOtherEnrollment(boolean value) {
            this.hasOtherEnrollment = value;
            return this;
        }

        FactsBuilder graduationRequestOpen(boolean value) {
            this.graduationRequestOpen = value;
            return this;
        }

        FactsBuilder cohortStart(LocalDate value) {
            this.cohortStart = value;
            return this;
        }

        FactsBuilder expectedGraduationOn(LocalDate value) {
            this.expectedGraduationOn = value;
            return this;
        }

        FactsBuilder subjects(TransitionSubjectFact... values) {
            this.subjects = List.of(values);
            return this;
        }

        FactsBuilder simulation(PendingSubjectView... values) {
            this.simulation = List.of(values);
            return this;
        }

        TransitionStudentFacts build() {
            return new TransitionStudentFacts(standing, hasOtherEnrollment, graduationRequestOpen, cohortStart,
                    expectedGraduationOn, EFFECTIVE_FROM, TODAY, subjects, simulation);
        }
    }
}
