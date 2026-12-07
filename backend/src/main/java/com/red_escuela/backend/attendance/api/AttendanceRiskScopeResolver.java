package com.red_escuela.backend.attendance.api;

import com.red_escuela.backend.identity.api.PreceptorScopeFinder;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class AttendanceRiskScopeResolver {

    private static final String FULL_VISIBILITY_PERMISSION = "attendance.read_all_change_requests";
    private static final String FULL_VISIBILITY_LEGACY_ROLES = "ROLE_ADMINISTRATIVO,ROLE_SUBDIRECTOR,ROLE_DIRECTOR";

    private final PreceptorScopeFinder preceptorScopeFinder;
    private final PermissionGate permissionGate;

    public AttendanceRiskScopeResolver(PreceptorScopeFinder preceptorScopeFinder, PermissionGate permissionGate) {
        this.preceptorScopeFinder = preceptorScopeFinder;
        this.permissionGate = permissionGate;
    }

    public AttendanceRiskScope scopeForCurrentUser(Long programId, Long termId, AttendanceRiskStatus status) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return limited(programId, termId, status, Set.of(), Set.of());
        }
        if (permissionGate.allows(authentication, FULL_VISIBILITY_PERMISSION, FULL_VISIBILITY_LEGACY_ROLES)) {
            return new AttendanceRiskScope(programId, termId, status);
        }
        Long personId = Long.valueOf(authentication.getName());
        return limited(programId, termId, status, preceptorScopeFinder.assignedSubjectSectionIds(personId),
                preceptorScopeFinder.assignedProgramCohortIds(personId));
    }

    private AttendanceRiskScope limited(Long programId, Long termId, AttendanceRiskStatus status,
                                        Set<Long> subjectSectionIds, Set<Long> programCohortIds) {
        return new AttendanceRiskScope(programId, termId, status, false, subjectSectionIds, programCohortIds);
    }
}
