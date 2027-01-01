package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.Permission;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.PermissionRoleNotEligibleException;
import com.red_escuela.backend.identity.exception.SensitivePermissionConfirmationRequiredException;
import org.springframework.stereotype.Component;

import java.util.Collection;

@Component
public class RolePermissionValidator {

    public void requireEligible(Collection<Permission> permissions, Role role) {
        permissions.stream()
                .filter(permission -> !PermissionRoleEligibility.isEligible(permission, role))
                .findFirst()
                .ifPresent(permission -> {
                    throw new PermissionRoleNotEligibleException(permission.getCode(), role.getName());
                });
    }

    public void requireSensitiveConfirmation(Collection<Permission> permissions, Boolean sensitiveConfirmed) {
        if (Boolean.TRUE.equals(sensitiveConfirmed)) {
            return;
        }
        permissions.stream()
                .filter(Permission::isSensitive)
                .findFirst()
                .ifPresent(permission -> {
                    throw new SensitivePermissionConfirmationRequiredException(permission.getCode());
                });
    }
}
