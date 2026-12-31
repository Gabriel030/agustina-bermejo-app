package com.red_escuela.backend.graduation.certificate.source;

import com.red_escuela.backend.graduation.certificate.exception.GraduationCertificateNotEligibleException;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentFinder;
import com.red_escuela.backend.enrollment.api.CourseSectionOutcomeFinder;
import com.red_escuela.backend.enrollment.api.CourseSectionOutcomeView;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.graduation.entity.CertificateReviewStatus;
import com.red_escuela.backend.graduation.entity.GraduationRequest;
import com.red_escuela.backend.graduation.entity.GraduationRequestStatus;
import com.red_escuela.backend.graduation.exception.GraduationCertificateReviewRequiredException;
import com.red_escuela.backend.graduation.repository.GraduationRequestRepository;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Program;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Optional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GraduationSourceTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-05T12:00:00Z"), ZoneOffset.UTC);
    private final GraduationDebtCheck debtCheck = mock(GraduationDebtCheck.class);
    private final GraduationSnapshotFactory snapshotFactory = mock(GraduationSnapshotFactory.class);
    private final ProgramEnrollmentFinder programFinder = mock(ProgramEnrollmentFinder.class);
    private final CourseEnrollmentFinder courseFinder = mock(CourseEnrollmentFinder.class);
    private final CourseSectionOutcomeFinder outcomeFinder = mock(CourseSectionOutcomeFinder.class);
    private final GraduationRequestRepository graduationRequestRepository = mock(GraduationRequestRepository.class);
    private final ProgramGraduationSource programSource = new ProgramGraduationSource(programFinder, debtCheck, snapshotFactory,
            graduationRequestRepository);
    private final CourseGraduationSource courseSource = new CourseGraduationSource(courseFinder, outcomeFinder, debtCheck,
            snapshotFactory, clock);

    private Student student() {
        Student student = new Student();
        student.setId(7L);
        return student;
    }

    private ProgramEnrollment program(ProgramEnrollmentStatus status) {
        ProgramEnrollment enrollment = new ProgramEnrollment();
        enrollment.setStudent(student());
        enrollment.setStatus(status);
        enrollment.setCompletionDate(status == ProgramEnrollmentStatus.COMPLETED ? LocalDateTime.of(2026, 7, 15, 10, 0) : null);
        when(programFinder.requireById(1L)).thenReturn(enrollment);
        return enrollment;
    }

    private void course(EnrollmentStatus status, CourseSectionOutcomeView outcome) {
        CourseEnrollment enrollment = new CourseEnrollment();
        enrollment.setStudent(student());
        enrollment.setStatus(status);
        when(courseFinder.requireById(2L)).thenReturn(enrollment);
        when(outcomeFinder.outcomeOf(2L)).thenReturn(outcome);
    }

    @Test
    void notCompletedEnrollmentIsNotEligible() {
        program(ProgramEnrollmentStatus.ENROLLED);

        assertThatThrownBy(() -> programSource.requireEligible(1L)).isInstanceOf(GraduationCertificateNotEligibleException.class);
    }

    @Test
    void completedEnrollmentWithDebtIsNotEligible() {
        program(ProgramEnrollmentStatus.COMPLETED);
        when(debtCheck.hasDebt(7L)).thenReturn(true);

        assertThatThrownBy(() -> programSource.requireEligible(1L)).isInstanceOf(GraduationCertificateNotEligibleException.class);
    }

    @Test
    void completedEnrollmentWithoutDebtIsEligible() {
        program(ProgramEnrollmentStatus.COMPLETED);

        assertThatCode(() -> programSource.requireEligible(1L)).doesNotThrowAnyException();
    }

    @Test
    void courseWithoutActiveModulesIsNotEligible() {
        course(EnrollmentStatus.IN_PROGRESS, new CourseSectionOutcomeView(0, 0, null));

        assertThatThrownBy(() -> courseSource.requireEligible(2L)).isInstanceOf(GraduationCertificateNotEligibleException.class);
    }

    @Test
    void courseBeforeTermEndIsNotEligible() {
        course(EnrollmentStatus.IN_PROGRESS, new CourseSectionOutcomeView(2, 2, LocalDate.of(2026, 11, 5)));

        assertThatThrownBy(() -> courseSource.requireEligible(2L)).isInstanceOf(GraduationCertificateNotEligibleException.class);
    }

    @Test
    void withdrawnEnrollmentIsNotEligible() {
        course(EnrollmentStatus.WITHDRAWN, new CourseSectionOutcomeView(2, 2, LocalDate.of(2026, 7, 1)));

        assertThatThrownBy(() -> courseSource.requireEligible(2L)).isInstanceOf(GraduationCertificateNotEligibleException.class);
    }

    @Test
    void courseWithUnapprovedModuleIsNotEligible() {
        course(EnrollmentStatus.IN_PROGRESS, new CourseSectionOutcomeView(3, 2, LocalDate.of(2026, 7, 1)));

        assertThatThrownBy(() -> courseSource.requireEligible(2L)).isInstanceOf(GraduationCertificateNotEligibleException.class);
    }

    @Test
    void finishedCourseWithAllModulesApprovedIsEligible() {
        course(EnrollmentStatus.IN_PROGRESS, new CourseSectionOutcomeView(3, 3, LocalDate.of(2026, 11, 4)));

        assertThatCode(() -> courseSource.requireEligible(2L)).doesNotThrowAnyException();
    }

    private void approvedRequestWithReview(CertificateReviewStatus reviewStatus) {
        GraduationRequest request = new GraduationRequest();
        request.setId(55L);
        request.setStatus(GraduationRequestStatus.APPROVED);
        request.setCertificateReviewStatus(reviewStatus);
        when(graduationRequestRepository.findFirstByProgramEnrollmentIdAndStatusOrderByIdDesc(1L, GraduationRequestStatus.APPROVED))
                .thenReturn(Optional.of(request));
    }

    @ParameterizedTest
    @EnumSource(value = CertificateReviewStatus.class, names = {"PENDING_REVIEW", "DISABLED"})
    void unreviewedOrDisabledGraduationBlocksCertificateBeforeDebtCheck(CertificateReviewStatus reviewStatus) {
        program(ProgramEnrollmentStatus.COMPLETED);
        approvedRequestWithReview(reviewStatus);

        assertThatThrownBy(() -> programSource.requireEligible(1L))
                .isInstanceOfSatisfying(GraduationCertificateReviewRequiredException.class,
                        e -> assertThat(e.getReviewStatus()).isEqualTo(reviewStatus.name()));
        verifyNoInteractions(debtCheck);
    }

    @ParameterizedTest
    @EnumSource(value = CertificateReviewStatus.class, names = {"ENABLED", "NOT_REQUIRED"})
    void enabledOrNotRequiredGraduationKeepsDebtRuleAndEligibility(CertificateReviewStatus reviewStatus) {
        program(ProgramEnrollmentStatus.COMPLETED);
        approvedRequestWithReview(reviewStatus);

        assertThatCode(() -> programSource.requireEligible(1L)).doesNotThrowAnyException();

        when(debtCheck.hasDebt(7L)).thenReturn(true);
        assertThatThrownBy(() -> programSource.requireEligible(1L)).isInstanceOf(GraduationCertificateNotEligibleException.class);
    }

    @Test
    void completedEnrollmentWithoutAnyGraduationRequestKeepsBeingEligible() {
        program(ProgramEnrollmentStatus.COMPLETED);
        when(graduationRequestRepository.findFirstByProgramEnrollmentIdAndStatusOrderByIdDesc(1L, GraduationRequestStatus.APPROVED))
                .thenReturn(Optional.empty());

        assertThatCode(() -> programSource.requireEligible(1L)).doesNotThrowAnyException();
    }

    @Test
    void importedRegistryNumberIsReadTrimmedFromTheApprovedRequest() {
        GraduationRequest request = new GraduationRequest();
        request.setRegistryNumber("  REG-2024-0317 ");
        when(graduationRequestRepository.findFirstByProgramEnrollmentIdAndStatusOrderByIdDesc(5L, GraduationRequestStatus.APPROVED))
                .thenReturn(Optional.of(request));

        assertThat(programSource.importedRegistryNumberOf(5L)).contains("REG-2024-0317");
    }

    @Test
    void blankOrMissingImportedRegistryNumberIsEmpty() {
        GraduationRequest request = new GraduationRequest();
        request.setRegistryNumber("   ");
        when(graduationRequestRepository.findFirstByProgramEnrollmentIdAndStatusOrderByIdDesc(5L, GraduationRequestStatus.APPROVED))
                .thenReturn(Optional.of(request));

        assertThat(programSource.importedRegistryNumberOf(5L)).isEmpty();
        assertThat(programSource.importedRegistryNumberOf(6L)).isEmpty();
    }

    @Test
    void courseSourceHasNoImportedRegistryNumber() {
        assertThat(courseSource.importedRegistryNumberOf(5L)).isEmpty();
    }

    private void snapshotOfProgram(String name, String awardedTitle) {
        ProgramEnrollment enrollment = program(ProgramEnrollmentStatus.COMPLETED);
        Program program = new Program();
        program.setName(name);
        program.setAwardedTitle(awardedTitle);
        enrollment.setProgram(program);
        com.red_escuela.backend.academicstructure.entity.CurriculumPlan plan = new com.red_escuela.backend.academicstructure.entity.CurriculumPlan();
        plan.setTotalHoursRequired(100);
        enrollment.setPlan(plan);
        programSource.snapshotOf(1L);
    }

    private void snapshotOfCourse(String name, String awardedTitle) {
        course(EnrollmentStatus.IN_PROGRESS, new CourseSectionOutcomeView(3, 3, LocalDate.of(2026, 7, 1)));
        CourseEnrollment enrollment = courseFinder.requireById(2L);
        Course course = new Course();
        course.setName(name);
        course.setAwardedTitle(awardedTitle);
        enrollment.setCourse(course);
        courseSource.snapshotOf(2L);
    }

    @Test
    void programCertificateUsesTheAwardedTitleWhenThereIsOne() {
        snapshotOfProgram("Tecnicatura en Gestión", "  Técnico Superior en Gestión ");

        verify(snapshotFactory).create(any(), eq("la carrera"), eq("Técnico Superior en Gestión"), any(), any(), any());
    }

    @Test
    void programCertificateFallsBackToTheNameWithoutAwardedTitle() {
        snapshotOfProgram("Tecnicatura en Gestión", "   ");

        verify(snapshotFactory).create(any(), eq("la carrera"), eq("Tecnicatura en Gestión"), any(), any(), any());
    }

    @Test
    void courseCertificateUsesTheAwardedTitleWhenThereIsOne() {
        snapshotOfCourse("Contabilidad básica", "Operador Contable");

        verify(snapshotFactory).create(any(), eq("el curso"), eq("Operador Contable"), any(), any(), any());
    }

    @Test
    void courseCertificateFallsBackToTheNameWithoutAwardedTitle() {
        snapshotOfCourse("Contabilidad básica", null);

        verify(snapshotFactory).create(any(), eq("el curso"), eq("Contabilidad básica"), any(), any(), any());
    }
}
