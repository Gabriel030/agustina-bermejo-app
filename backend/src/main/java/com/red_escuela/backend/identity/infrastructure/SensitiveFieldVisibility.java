package com.red_escuela.backend.identity.infrastructure;

import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SensitiveFieldVisibility {

    static final String WITHDRAWAL_REASON_PERMISSION = "identity.read_student_withdrawal_reason";
    static final String WITHDRAWAL_REASON_LEGACY_ROLES = "ROLE_ADMINISTRATIVO,ROLE_DIRECTOR";
    static final String FAILED_LOGIN_ATTEMPTS_PERMISSION = "identity.read_staff_failed_login_attempts";
    static final String FAILED_LOGIN_ATTEMPTS_LEGACY_ROLES = "ROLE_DIRECTOR";

    private final PermissionGate permissionGate;

    public SensitiveFieldVisibility(PermissionGate permissionGate) {
        this.permissionGate = permissionGate;
    }

    public boolean currentActorSeesStudentWithdrawalReason() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return permissionGate.allowsWithoutInheritance(authentication, WITHDRAWAL_REASON_PERMISSION, WITHDRAWAL_REASON_LEGACY_ROLES);
    }

    public boolean currentActorSeesStaffFailedLoginAttempts() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return permissionGate.allows(authentication, FAILED_LOGIN_ATTEMPTS_PERMISSION, FAILED_LOGIN_ATTEMPTS_LEGACY_ROLES);
    }
}
