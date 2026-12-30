package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class GradePublicationAuthorityChecker {

    private static final String AUTHORIZE_PERMISSION = "evaluation.authorize_grade_publication";

    private final PermissionGate permissionGate;

    public GradePublicationAuthorityChecker(PermissionGate permissionGate) {
        this.permissionGate = permissionGate;
    }

    public boolean currentActorCanAuthorize() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return permissionGate.allows(authentication, AUTHORIZE_PERMISSION);
    }
}
