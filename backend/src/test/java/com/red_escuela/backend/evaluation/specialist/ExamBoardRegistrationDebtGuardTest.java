package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.enrollment.api.EnrollmentFeeRequirementPort;
import com.red_escuela.backend.enrollment.api.LateExamApprovalChecker;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.CourseSubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardInstructor;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.evaluation.repository.GradeItemRepository;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import com.red_escuela.backend.shared.module.DebtBlockGuardPort;
import com.red_escuela.backend.shared.module.DebtBlockOverride;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.DebtBlockDecision;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("D-548")
class ExamBoardRegistrationDebtGuardTest {

    private static final ZoneId ZONE = ZoneId.of("UTC");
    private static final LocalDateTime NOW = LocalDateTime.of(2029, 5, 1, 10, 0);
    private static final Long STUDENT_ID = 9L;

    private final ExamBoardRepository examBoardRepository = mock(ExamBoardRepository.class);
    private final SectionEnrollmentFinder sectionEnrollmentFinder = mock(SectionEnrollmentFinder.class);
    private final EnrollmentFeeRequirementPort feePort = mock(EnrollmentFeeRequirementPort.class);
    private final FinalExamEligibilityEvaluator eligibilityEvaluator = mock(FinalExamEligibilityEvaluator.class);
    private final ExamBoardRegistrationRepository registrationRepository = mock(ExamBoardRegistrationRepository.class);
    private final DebtBlockGuardPort debtGuard = mock(DebtBlockGuardPort.class);
    private ExamBoardRegistrationManager manager;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE);
        manager = new ExamBoardRegistrationManager(registrationRepository, examBoardRepository, sectionEnrollmentFinder,
                mock(LateExamApprovalChecker.class), eligibilityEvaluator, mock(FinalExamPrerequisiteChecker.class), feePort,
                mock(GradeItemRepository.class), debtGuard, mock(ExamBoardCapacityKeeper.class),
                org.mockito.Mockito.mock(com.red_escuela.backend.shared.module.ExamRightPort.class), clock);
        ExamBoard board = new ExamBoard();
        board.setId(10L);
        board.setExamDate(NOW.plusDays(10));
        board.setStatus(ExamBoardStatus.SCHEDULED);
        board.setTribunal(List.of(new ExamBoardInstructor()));
        when(examBoardRepository.findById(10L)).thenReturn(Optional.of(board));
    }

    private Student student() {
        Student student = new Student();
        student.setId(STUDENT_ID);
        return student;
    }

    private void programEnrollment() {
        SubjectSectionEnrollment enrollment = mock(SubjectSectionEnrollment.class);
        ProgramEnrollment programEnrollment = mock(ProgramEnrollment.class);
        SubjectSection section = new SubjectSection();
        section.setSubject(new Subject());
        when(programEnrollment.getId()).thenReturn(7L);
        when(enrollment.getStudent()).thenReturn(student());
        when(enrollment.getProgramEnrollment()).thenReturn(programEnrollment);
        when(enrollment.getSubjectSection()).thenReturn(section);
        when(sectionEnrollmentFinder.findProgramEnrollment(5L)).thenReturn(enrollment);
    }

    private void courseEnrollment() {
        CourseSubjectSectionEnrollment enrollment = mock(CourseSubjectSectionEnrollment.class);
        when(enrollment.getStudent()).thenReturn(student());
        when(sectionEnrollmentFinder.findCourseEnrollment(6L)).thenReturn(enrollment);
    }

    @Test
    void debtBlockRejectsProgramRegistrationAndNothingIsSaved() {
        programEnrollment();
        doThrow(new IllegalStateException("blocked by debt")).when(debtGuard).verifyAllowedInTerm(eq(STUDENT_ID), eq(DebtBlockContext.FINAL_EXAM), any(), isNull());

        assertThatThrownBy(() -> manager.registerProgramEnrollment(10L, 5L)).hasMessage("blocked by debt");

        verify(registrationRepository, never()).save(any());
        verify(registrationRepository, never()).saveAndFlush(any());
    }

    @Test
    void debtBlockRejectsCourseRegistrationAndNothingIsSaved() {
        courseEnrollment();
        doThrow(new IllegalStateException("blocked by debt")).when(debtGuard).verifyAllowedInTerm(eq(STUDENT_ID), eq(DebtBlockContext.FINAL_EXAM), eq(DebtBlockOverride.GENERAL), isNull());

        assertThatThrownBy(() -> manager.registerCourseEnrollment(10L, 6L)).hasMessage("blocked by debt");

        verify(registrationRepository, never()).save(any());
        verify(registrationRepository, never()).saveAndFlush(any());
    }

    @Test
    void debtGuardReceivesTheTermOfTheExamBoard() {
        programEnrollment();
        Term term = new Term();
        term.setId(33L);
        examBoardRepository.findById(10L).orElseThrow().setTerm(term);
        doThrow(new IllegalStateException("stop")).when(eligibilityEvaluator).requireEligibleToRegister(any(SubjectSectionEnrollment.class));

        assertThatThrownBy(() -> manager.registerProgramEnrollment(10L, 5L)).hasMessage("stop");

        verify(debtGuard).verifyAllowedInTerm(eq(STUDENT_ID), eq(DebtBlockContext.FINAL_EXAM), any(), eq(33L));
    }

    @Test
    void enrollmentFeeRejectionTakesPrecedenceOverTheDebtCap() {
        programEnrollment();
        doThrow(new IllegalStateException("fee unpaid")).when(feePort).requireForCurrentPeriod(any(), any());

        assertThatThrownBy(() -> manager.registerProgramEnrollment(10L, 5L)).hasMessage("fee unpaid");

        InOrder order = inOrder(feePort, debtGuard);
        order.verify(feePort).requireForCurrentPeriod(any(), any());
        verify(debtGuard, never()).verifyAllowedInTerm(any(), any(), any(), any());
    }

    @Test
    void debtGuardRunsRightAfterTheEnrollmentFeeCheck() {
        programEnrollment();
        doThrow(new IllegalStateException("stop")).when(eligibilityEvaluator).requireEligibleToRegister(any(SubjectSectionEnrollment.class));

        assertThatThrownBy(() -> manager.registerProgramEnrollment(10L, 5L)).hasMessage("stop");

        InOrder order = inOrder(feePort, debtGuard);
        order.verify(feePort).requireForCurrentPeriod(any(), any());
        order.verify(debtGuard).verifyAllowedInTerm(eq(STUDENT_ID), eq(DebtBlockContext.FINAL_EXAM), any(), isNull());
    }

    @Test
    void debtDecisionOfTheStudentUsesTheSubjectOverrideAndTheTermOfTheExamBoard() {
        programEnrollment();
        Term term = new Term();
        term.setId(33L);
        examBoardRepository.findById(10L).orElseThrow().setTerm(term);
        DebtBlockDecision expected = DebtBlockDecision.of(false, 2, Money.of(new BigDecimal("500.00"), Currency.ARS), false);
        when(debtGuard.decideInTerm(eq(STUDENT_ID), eq(DebtBlockContext.FINAL_EXAM), eq(DebtBlockOverride.GENERAL), eq(33L))).thenReturn(expected);

        DebtBlockDecision decision = manager.decideDebtBlockOfStudent(STUDENT_ID, 10L, 5L);

        assertThat(decision).isEqualTo(expected);
        verify(sectionEnrollmentFinder).requireProgramEnrollmentOf(5L, STUDENT_ID);
    }

    @Test
    void debtDecisionOfAnEnrollmentOfAnotherStudentIsRejected() {
        doThrow(new IllegalStateException("not yours")).when(sectionEnrollmentFinder).requireProgramEnrollmentOf(5L, STUDENT_ID);

        assertThatThrownBy(() -> manager.decideDebtBlockOfStudent(STUDENT_ID, 10L, 5L)).hasMessage("not yours");

        verify(debtGuard, never()).decideInTerm(any(), any(), any(), any());
    }
}
