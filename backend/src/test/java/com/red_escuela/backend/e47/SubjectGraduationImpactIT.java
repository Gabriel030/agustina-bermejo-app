package com.red_escuela.backend.e47;

import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.api.SubjectNotFoundException;
import com.red_escuela.backend.e34b.ReproductionFixture;
import com.red_escuela.backend.enrollment.api.ProgramProgressReader;
import com.red_escuela.backend.enrollment.api.ProgramProgressView;
import com.red_escuela.backend.enrollment.dto.SubjectGraduationImpactResponse;
import com.red_escuela.backend.enrollment.dto.SubjectGraduationImpactResponse.GraduationImpactEnrollmentResponse;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.usecase.curriculumprogress.PreviewSubjectGraduationImpactUseCase;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.StatusType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SubjectGraduationImpactIT extends ReproductionFixture {

    @Autowired
    private PreviewSubjectGraduationImpactUseCase previewSubjectGraduationImpactUseCase;
    @Autowired
    private ProgramProgressReader programProgressReader;

    private Program program;
    private Subject algebra;
    private Subject history;
    private Term term;

    @BeforeEach
    void programWithTwoMandatorySubjects() {
        program = program(4);
        algebra = subject("Algebra");
        history = subject("Historia");
        programSubject(program, algebra, 4, StatusType.ACTIVE);
        programSubject(program, history, 4, StatusType.ACTIVE);
        term = term(LocalDateTime.of(2026, 3, 1, 0, 0), LocalDateTime.of(2026, 7, 1, 0, 0));
    }

    @Test
    void givenStudentMissingOnlyTheSubject_whenPreviewExcludingIt_thenTheEnrollmentBecomesEligible() {
        ProgramEnrollment enrollment = enrollmentApproving(ProgramEnrollmentStatus.ENROLLED, algebra);

        SubjectGraduationImpactResponse response = previewSubjectGraduationImpactUseCase
                .previewSubjectGraduationImpact(history.getId(), true);

        assertThat(response.affectedCount()).isEqualTo(1);
        GraduationImpactEnrollmentResponse affected = response.affected().get(0);
        assertThat(affected.programEnrollmentId()).isEqualTo(enrollment.getId());
        assertThat(affected.subjectApproved()).isFalse();
        assertThat(affected.eligibleToCompleteNow()).isFalse();
        assertThat(affected.eligibleToCompleteAfter()).isTrue();
    }

    @Test
    void givenRequestedValueEqualsTheCurrentOne_whenPreview_thenNothingChanges() {
        enrollmentApproving(ProgramEnrollmentStatus.ENROLLED, algebra);

        SubjectGraduationImpactResponse response = previewSubjectGraduationImpactUseCase
                .previewSubjectGraduationImpact(history.getId(), false);

        assertThat(response.affectedCount()).isZero();
        assertThat(response.affected()).isEmpty();
    }

    @Test
    void givenStudentThatAlreadyGraduated_whenPreview_thenItIsLeftOutBecauseTheChangeOnlyRulesNewCalculations() {
        enrollmentApproving(ProgramEnrollmentStatus.COMPLETED, algebra);

        SubjectGraduationImpactResponse response = previewSubjectGraduationImpactUseCase
                .previewSubjectGraduationImpact(history.getId(), true);

        assertThat(response.affected()).isEmpty();
    }

    @Test
    void givenStudentWhoApprovedTheSubject_whenPreviewExcludingIt_thenEligibilityIsKeptAndItIsNotListed() {
        enrollmentApproving(ProgramEnrollmentStatus.ENROLLED, algebra, history);

        SubjectGraduationImpactResponse response = previewSubjectGraduationImpactUseCase
                .previewSubjectGraduationImpact(history.getId(), true);

        assertThat(response.affected()).isEmpty();
    }

    @Test
    void givenStudentWhoApprovedTheSubjectAndNeedsItsCredits_whenPreviewExcludingIt_thenItLosesEligibility() {
        Program creditHungry = program(8);
        Subject physics = subject("Fisica");
        Subject chemistry = subject("Quimica");
        programSubject(creditHungry, physics, 4, StatusType.ACTIVE);
        programSubject(creditHungry, chemistry, 4, StatusType.ACTIVE);
        ProgramEnrollment enrollment = programEnrollment(student(), creditHungry, ProgramEnrollmentStatus.ENROLLED);
        approve(enrollment, physics);
        approve(enrollment, chemistry);
        flushAndClear();

        SubjectGraduationImpactResponse response = previewSubjectGraduationImpactUseCase
                .previewSubjectGraduationImpact(chemistry.getId(), true);

        assertThat(response.affected()).singleElement().satisfies(affected -> {
            assertThat(affected.subjectApproved()).isTrue();
            assertThat(affected.eligibleToCompleteNow()).isTrue();
            assertThat(affected.eligibleToCompleteAfter()).isFalse();
        });
    }

    @Test
    void givenStudentOfAnotherProgram_whenPreview_thenItIsNotListed() {
        Program otherProgram = program(4);
        Subject other = subject("Otra");
        programSubject(otherProgram, other, 4, StatusType.ACTIVE);
        ProgramEnrollment otherEnrollment = programEnrollment(student(), otherProgram, ProgramEnrollmentStatus.ENROLLED);
        approve(otherEnrollment, other);
        entityManager.flush();

        SubjectGraduationImpactResponse response = previewSubjectGraduationImpactUseCase
                .previewSubjectGraduationImpact(history.getId(), true);

        assertThat(response.affected()).isEmpty();
    }

    @Test
    void givenUnknownSubject_whenPreview_thenNotFound() {
        assertThatThrownBy(() -> previewSubjectGraduationImpactUseCase.previewSubjectGraduationImpact(-1L, true))
                .isInstanceOf(SubjectNotFoundException.class);
    }

    @Test
    void givenSubjectStoredAsExcludedFromGraduation_whenProgress_thenTheEnrollmentIsEligibleWithoutIt() {
        history.setExcludedFromGraduation(true);
        ProgramEnrollment enrollment = enrollmentApproving(ProgramEnrollmentStatus.ENROLLED, algebra);

        ProgramProgressView progress = programProgressReader.calculateProgress(enrollment.getId());

        assertThat(progress.pendingMandatorySubjects()).isEmpty();
        assertThat(progress.eligibleToComplete()).isTrue();
    }

    @Test
    void givenSubjectStoredAsExcludedFromAverage_whenProgress_thenItsScoreIsNotAveraged() {
        history.setExcludedFromAverage(true);
        ProgramEnrollment enrollment = programEnrollment(student(), program, ProgramEnrollmentStatus.ENROLLED);
        approve(enrollment, algebra, "8.00");
        approve(enrollment, history, "2.00");
        flushAndClear();

        ProgramProgressView progress = programProgressReader.calculateProgress(enrollment.getId());

        assertThat(progress.overallAverage().value()).isEqualByComparingTo("8.00");
        assertThat(progress.eligibleToComplete()).isTrue();
    }

    private ProgramEnrollment enrollmentApproving(ProgramEnrollmentStatus status, Subject... approved) {
        ProgramEnrollment enrollment = programEnrollment(student(), program, status);
        for (Subject subject : approved) {
            approve(enrollment, subject);
        }
        flushAndClear();
        return enrollment;
    }

    private void approve(ProgramEnrollment enrollment, Subject subject) {
        approve(enrollment, subject, "8.00");
    }

    private void approve(ProgramEnrollment enrollment, Subject subject, String score) {
        var sectionEnrollment = sectionEnrollment(enrollment, section(subject, term), EnrollmentStatus.APPROVED);
        sectionEnrollment.setFinalScore(Grade.of(new BigDecimal(score)));
        sectionEnrollment.setFinalScoreDate(LocalDate.of(2026, 7, 1));
    }
}
