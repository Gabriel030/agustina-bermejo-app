package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.CurrentInstructorIdFinder;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ExamBoardTribunalScopeResolver {

    private static final String READ_ALL_PERMISSION = "evaluation.read_all_exam_boards";
    private static final String READ_ALL_LEGACY_ROLES = "ROLE_PRECEPTOR,ROLE_ADMINISTRATIVO,ROLE_DIRECTOR";

    private final PermissionGate permissionGate;
    private final CurrentInstructorIdFinder currentInstructorIdFinder;
    private final ExamBoardManager examBoardManager;

    public ExamBoardTribunalScopeResolver(PermissionGate permissionGate, CurrentInstructorIdFinder currentInstructorIdFinder, ExamBoardManager examBoardManager) {
        this.permissionGate = permissionGate;
        this.currentInstructorIdFinder = currentInstructorIdFinder;
        this.examBoardManager = examBoardManager;
    }

    public Optional<Long> restrictedInstructorIdOfCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (permissionGate.allows(authentication, READ_ALL_PERMISSION, READ_ALL_LEGACY_ROLES)) {
            return Optional.empty();
        }
        return Optional.of(currentInstructorIdFinder.currentInstructorId());
    }

    public List<ExamBoard> listVisibleToCurrentUser(ExamBoardStatus status) {
        Optional<Long> restrictedInstructorId = restrictedInstructorIdOfCurrentUser();
        if (restrictedInstructorId.isEmpty()) {
            return examBoardManager.list(status);
        }
        return examBoardManager.listForTribunalMember(restrictedInstructorId.get(), status);
    }

    public void requireCurrentUserCanSee(Long examBoardId) {
        restrictedInstructorIdOfCurrentUser()
                .ifPresent(instructorId -> examBoardManager.requireTribunalMember(examBoardId, instructorId));
    }
}
