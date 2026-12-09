package com.red_escuela.backend.evaluation.api;

import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.service.CurrentInstructorService;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.exception.NotExamBoardTribunalMemberException;
import com.red_escuela.backend.evaluation.repository.ExamBoardInstructorRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExamBoardAttendanceReaderStaffAccessTest {

    private static final long BOARD_ID = 3L;
    private static final long INSTRUCTOR_ID = 55L;
    private static final String STAFF_PERMISSION = "evaluation.act_as_exam_board_staff";

    private final ExamBoardRepository examBoardRepository = mock(ExamBoardRepository.class);
    private final ExamBoardInstructorRepository examBoardInstructorRepository = mock(ExamBoardInstructorRepository.class);
    private final CurrentInstructorService currentInstructorService = mock(CurrentInstructorService.class);
    private final PermissionGate permissionGate = mock(PermissionGate.class);
    private final ExamBoardAttendanceReader reader = new ExamBoardAttendanceReader(examBoardRepository,
            examBoardInstructorRepository, mock(ExamBoardRegistrationRepository.class), currentInstructorService, permissionGate);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void actorHoldsStaffPermission(boolean holds) {
        Authentication authentication = new UsernamePasswordAuthenticationToken("7", "n/a", List.of());
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(permissionGate.allows(any(Authentication.class), eq(STAFF_PERMISSION))).thenReturn(holds);
        when(examBoardRepository.findById(BOARD_ID)).thenReturn(Optional.of(mock(ExamBoard.class)));
        Instructor instructor = mock(Instructor.class);
        when(instructor.getId()).thenReturn(INSTRUCTOR_ID);
        when(currentInstructorService.resolveCurrentInstructor()).thenReturn(instructor);
        when(examBoardInstructorRepository.existsByExamBoardIdAndInstructorId(BOARD_ID, INSTRUCTOR_ID)).thenReturn(false);
    }

    @Test
    void actorWithStaffPermissionIsStaffAndSeesBoardsOutsideTheirTribunal() {
        actorHoldsStaffPermission(true);

        assertThat(reader.actorIsStaff()).isTrue();
        assertThatCode(() -> reader.requireAccess(BOARD_ID)).doesNotThrowAnyException();
    }

    @Test
    void actorWithoutStaffPermissionMustBelongToTheTribunal() {
        actorHoldsStaffPermission(false);

        assertThat(reader.actorIsStaff()).isFalse();
        assertThatThrownBy(() -> reader.requireAccess(BOARD_ID)).isInstanceOf(NotExamBoardTribunalMemberException.class);
    }
}
