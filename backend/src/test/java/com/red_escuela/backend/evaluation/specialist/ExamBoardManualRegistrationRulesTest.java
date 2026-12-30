package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.enrollment.api.EnrollmentFeeRequirementPort;
import com.red_escuela.backend.enrollment.api.LateExamApprovalChecker;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardManualRegistrationCheck;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.exception.ExamBoardRegistrationWindowClosedException;
import com.red_escuela.backend.evaluation.exception.MaxExamAttemptsExceededException;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.evaluation.repository.GradeItemRepository;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.shared.module.DebtBlockGuardPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Tag("D-548")
class ExamBoardManualRegistrationRulesTest {

    private static final ZoneId ZONE = ZoneId.of("UTC");
    private static final LocalDateTime NOW = LocalDateTime.of(2029, 5, 1, 10, 0);
    private static final Set<ExamBoardManualRegistrationCheck> ALL_CHECKS = Set.of(
            ExamBoardManualRegistrationCheck.PREREQUISITES, ExamBoardManualRegistrationCheck.REGISTRATION_WINDOW);

    private final ExamBoardRepository examBoardRepository = mock(ExamBoardRepository.class);
    private final SectionEnrollmentFinder sectionEnrollmentFinder = mock(SectionEnrollmentFinder.class);
    private final FinalExamPrerequisiteChecker prerequisiteChecker = mock(FinalExamPrerequisiteChecker.class);
    private final ExamBoardRegistrationRepository registrationRepository = mock(ExamBoardRegistrationRepository.class);
    private final DebtBlockGuardPort debtGuard = mock(DebtBlockGuardPort.class);
    private ExamBoardRegistrationManager manager;
    private ExamBoard board;
    private Subject subject;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE);
        manager = new ExamBoardRegistrationManager(registrationRepository, examBoardRepository, sectionEnrollmentFinder,
                mock(LateExamApprovalChecker.class), mock(FinalExamEligibilityEvaluator.class), prerequisiteChecker,
                mock(EnrollmentFeeRequirementPort.class), mock(GradeItemRepository.class), debtGuard,
                mock(ExamBoardCapacityKeeper.class),
                org.mockito.Mockito.mock(com.red_escuela.backend.shared.module.ExamRightPort.class), clock);
        subject = new Subject();
        subject.setId(3L);
        board = new ExamBoard();
        board.setId(10L);
        board.setSubject(subject);
        board.setExamDate(NOW.plusDays(10));
        board.setStatus(ExamBoardStatus.SCHEDULED);
        when(examBoardRepository.findById(10L)).thenReturn(Optional.of(board));
        when(registrationRepository.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
        programEnrollment();
    }

    private void programEnrollment() {
        Student student = new Student();
        student.setId(9L);
        SubjectSectionEnrollment enrollment = mock(SubjectSectionEnrollment.class);
        ProgramEnrollment programEnrollment = mock(ProgramEnrollment.class);
        SubjectSection section = new SubjectSection();
        section.setSubject(subject);
        when(programEnrollment.getId()).thenReturn(7L);
        when(enrollment.getId()).thenReturn(5L);
        when(enrollment.getStudent()).thenReturn(student);
        when(enrollment.getProgramEnrollment()).thenReturn(programEnrollment);
        when(enrollment.getSubjectSection()).thenReturn(section);
        when(sectionEnrollmentFinder.findProgramEnrollment(5L)).thenReturn(enrollment);
    }

    @Test
    void skippingThePrerequisitesRegistersTheStudentEvenWhenTheyAreNotApproved() {
        doThrow(new IllegalStateException("prerequisites pending")).when(prerequisiteChecker)
                .requireAllApprovedOrWaived(any(), any(), any());

        ExamBoardRegistration registration = manager.registerProgramEnrollment(10L, 5L,
                Set.of(ExamBoardManualRegistrationCheck.PREREQUISITES));

        assertThat(registration.getExamBoard()).isSameAs(board);
    }

    @Test
    void withoutSkippingThePrerequisitesTheyStillBlockTheRegistration() {
        doThrow(new IllegalStateException("prerequisites pending")).when(prerequisiteChecker)
                .requireAllApprovedOrWaived(any(), any(), any());

        assertThatThrownBy(() -> manager.registerProgramEnrollment(10L, 5L, Set.of()))
                .hasMessage("prerequisites pending");
    }

    @Test
    void skippingTheWindowRegistersTheStudentAfterTheRegistrationEnded() {
        board.setRegistrationEnd(NOW.minusDays(1));

        ExamBoardRegistration registration = manager.registerProgramEnrollment(10L, 5L,
                Set.of(ExamBoardManualRegistrationCheck.REGISTRATION_WINDOW));

        assertThat(registration.getExamBoard()).isSameAs(board);
    }

    @Test
    void withoutSkippingTheWindowAClosedRegistrationRejectsTheStudent() {
        board.setRegistrationEnd(NOW.minusDays(1));

        assertThatThrownBy(() -> manager.registerProgramEnrollment(10L, 5L, Set.of()))
                .isInstanceOf(ExamBoardRegistrationWindowClosedException.class);
    }

    @Test
    void theDebtBlockStillRejectsTheRegistrationWhenEveryCheckIsSkipped() {
        doThrow(new IllegalStateException("blocked by debt")).when(debtGuard)
                .verifyAllowedInTerm(any(), any(), any(), any());

        assertThatThrownBy(() -> manager.registerProgramEnrollment(10L, 5L, ALL_CHECKS))
                .hasMessage("blocked by debt");
    }

    @Test
    void theMaximumOfAttemptsStillRejectsTheRegistrationWhenEveryCheckIsSkipped() {
        subject.setMaxFinalExamAttempts(1);
        when(registrationRepository.countByProgramSubjectSectionEnrollmentIdAndStatusNotIn(eq(5L), anyCollection()))
                .thenReturn(1L);

        assertThatThrownBy(() -> manager.registerProgramEnrollment(10L, 5L, ALL_CHECKS))
                .isInstanceOf(MaxExamAttemptsExceededException.class);
    }
}
