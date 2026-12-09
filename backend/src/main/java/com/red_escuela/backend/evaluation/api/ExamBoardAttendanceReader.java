package com.red_escuela.backend.evaluation.api;

import com.red_escuela.backend.academicstructure.service.CurrentInstructorService;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistrationStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotFoundException;
import com.red_escuela.backend.evaluation.exception.NotExamBoardTribunalMemberException;
import com.red_escuela.backend.evaluation.repository.ExamBoardInstructorRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.shared.permission.PermissionGate;
import java.util.List;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class ExamBoardAttendanceReader {

    private static final String ACT_AS_STAFF_PERMISSION = "evaluation.act_as_exam_board_staff";

    private final ExamBoardRepository examBoardRepository;
    private final ExamBoardInstructorRepository examBoardInstructorRepository;
    private final ExamBoardRegistrationRepository registrationRepository;
    private final CurrentInstructorService currentInstructorService;
    private final PermissionGate permissionGate;

    public ExamBoardAttendanceReader(ExamBoardRepository examBoardRepository, ExamBoardInstructorRepository examBoardInstructorRepository,
                                     ExamBoardRegistrationRepository registrationRepository,
                                     CurrentInstructorService currentInstructorService, PermissionGate permissionGate) {
        this.examBoardRepository = examBoardRepository;
        this.examBoardInstructorRepository = examBoardInstructorRepository;
        this.registrationRepository = registrationRepository;
        this.currentInstructorService = currentInstructorService;
        this.permissionGate = permissionGate;
    }

    public void requireAccess(Long examBoardId) {
        requireBoard(examBoardId);
        if (actorIsStaff()) {
            return;
        }
        Long instructorId = currentInstructorService.resolveCurrentInstructor().getId();
        if (!examBoardInstructorRepository.existsByExamBoardIdAndInstructorId(examBoardId, instructorId)) {
            throw new NotExamBoardTribunalMemberException(instructorId, examBoardId);
        }
    }

    private ExamBoard requireBoard(Long examBoardId) {
        return examBoardRepository.findById(examBoardId).orElseThrow(() -> new ExamBoardNotFoundException(examBoardId));
    }

    private ExamBoard requireBoardForUpdate(Long examBoardId) {
        return examBoardRepository.findByIdForUpdate(examBoardId).orElseThrow(() -> new ExamBoardNotFoundException(examBoardId));
    }

    public ExamBoardAttendanceView attendanceOf(Long examBoardId) {
        requireAccess(examBoardId);
        return viewOf(requireBoard(examBoardId));
    }

    public ExamBoardAttendanceView attendanceForUpdateOf(Long examBoardId) {
        requireAccess(examBoardId);
        return viewOf(requireBoardForUpdate(examBoardId));
    }

    private ExamBoardAttendanceView viewOf(ExamBoard board) {
        Long examBoardId = board.getId();
        List<ExamBoardAttendeeView> attendees = registrationRepository.findByExamBoardId(examBoardId).stream()
                .map(this::toAttendee)
                .toList();
        String subjectName = board.getSubject() != null ? board.getSubject().getName() : board.getCourseSubject().getName();
        return new ExamBoardAttendanceView(board.getId(), board.getStatus() == ExamBoardStatus.CLOSED,
                board.getExamDate().toLocalDate(), subjectName, attendees);
    }

    private ExamBoardAttendeeView toAttendee(ExamBoardRegistration registration) {
        Long studentId = registration.getProgramSubjectSectionEnrollment() != null
                ? registration.getProgramSubjectSectionEnrollment().getStudent().getId()
                : registration.getCourseSubjectSectionEnrollment().getStudent().getId();
        return new ExamBoardAttendeeView(registration.getId(), studentId, attendanceOf(registration.getStatus()));
    }

    private static ExamBoardAttendance attendanceOf(ExamBoardRegistrationStatus status) {
        return switch (status) {
            case GRADED -> ExamBoardAttendance.PRESENT;
            case ABSENT -> ExamBoardAttendance.ABSENT;
            case REGISTERED, WITHDRAWN -> ExamBoardAttendance.NOT_ATTENDING;
        };
    }

    public boolean actorIsStaff() {
        return permissionGate.allows(SecurityContextHolder.getContext().getAuthentication(), ACT_AS_STAFF_PERMISSION);
    }
}
