package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.enrollment.api.EnrollmentFeeRequirementPort;
import com.red_escuela.backend.enrollment.api.LateExamApprovalChecker;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardInstructor;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistrationStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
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
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Tag("D-548")
class ExamBoardRegistrationExistingDebtTest {

    private static final ZoneId ZONE = ZoneId.of("UTC");
    private static final LocalDateTime NOW = LocalDateTime.of(2029, 5, 1, 10, 0);
    private static final Long STUDENT_ID = 9L;
    private static final Long REGISTRATION_ID = 77L;

    private final ExamBoardRepository examBoardRepository = mock(ExamBoardRepository.class);
    private final SectionEnrollmentFinder sectionEnrollmentFinder = mock(SectionEnrollmentFinder.class);
    private final ExamBoardRegistrationRepository registrationRepository = mock(ExamBoardRegistrationRepository.class);
    private final GradeItemRepository gradeItemRepository = mock(GradeItemRepository.class);
    private final DebtBlockGuardPort debtGuard = mock(DebtBlockGuardPort.class);
    private ExamBoardRegistrationManager manager;
    private ExamBoardRegistration existingRegistration;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE);
        manager = new ExamBoardRegistrationManager(registrationRepository, examBoardRepository, sectionEnrollmentFinder,
                mock(LateExamApprovalChecker.class), mock(FinalExamEligibilityEvaluator.class), mock(FinalExamPrerequisiteChecker.class),
                mock(EnrollmentFeeRequirementPort.class), gradeItemRepository, debtGuard, mock(ExamBoardCapacityKeeper.class),
                org.mockito.Mockito.mock(com.red_escuela.backend.shared.module.ExamRightPort.class), clock);
        ExamBoard registeredBoard = scheduledBoard(10L);
        scheduledBoard(11L);
        existingRegistration = new ExamBoardRegistration();
        existingRegistration.setId(REGISTRATION_ID);
        existingRegistration.setExamBoard(registeredBoard);
        existingRegistration.setStatus(ExamBoardRegistrationStatus.REGISTERED);
        when(registrationRepository.findById(REGISTRATION_ID)).thenReturn(Optional.of(existingRegistration));
        when(registrationRepository.save(any(ExamBoardRegistration.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(registrationRepository.findByProgramSubjectSectionEnrollment_ProgramEnrollment_Student_Id(STUDENT_ID))
                .thenReturn(List.of(existingRegistration));
        doThrow(new IllegalStateException("blocked by debt")).when(debtGuard).verifyAllowedInTerm(any(), any(), any(), any());
    }

    private ExamBoard scheduledBoard(Long id) {
        ExamBoard board = new ExamBoard();
        board.setId(id);
        board.setExamDate(NOW.plusDays(10));
        board.setStatus(ExamBoardStatus.SCHEDULED);
        board.setTribunal(List.of(new ExamBoardInstructor()));
        when(examBoardRepository.findById(id)).thenReturn(Optional.of(board));
        return board;
    }

    private void studentEnrollment() {
        Student student = new Student();
        student.setId(STUDENT_ID);
        SubjectSectionEnrollment enrollment = mock(SubjectSectionEnrollment.class);
        ProgramEnrollment programEnrollment = mock(ProgramEnrollment.class);
        SubjectSection section = new SubjectSection();
        section.setSubject(new Subject());
        when(programEnrollment.getId()).thenReturn(7L);
        when(enrollment.getStudent()).thenReturn(student);
        when(enrollment.getProgramEnrollment()).thenReturn(programEnrollment);
        when(enrollment.getSubjectSection()).thenReturn(section);
        when(sectionEnrollmentFinder.findProgramEnrollment(5L)).thenReturn(enrollment);
    }

    @Test
    void existingRegistrationStaysRegisteredWhenTheDebtBlocksAnotherRegistrationAttempt() {
        studentEnrollment();

        assertThatThrownBy(() -> manager.registerProgramEnrollment(11L, 5L)).hasMessage("blocked by debt");

        assertThat(manager.listByStudent(STUDENT_ID)).containsExactly(existingRegistration);
        assertThat(existingRegistration.getStatus()).isEqualTo(ExamBoardRegistrationStatus.REGISTERED);
    }

    @Test
    void studentOverTheDebtCapCanStillWithdrawAnExistingRegistration() {
        manager.withdraw(REGISTRATION_ID);

        assertThat(existingRegistration.getStatus()).isEqualTo(ExamBoardRegistrationStatus.WITHDRAWN);
    }
}
