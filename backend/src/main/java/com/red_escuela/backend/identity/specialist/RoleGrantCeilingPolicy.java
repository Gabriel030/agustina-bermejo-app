package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.RoleExceedsActorPermissionsException;
import com.red_escuela.backend.identity.exception.RoleNotAssignableByActorException;
import com.red_escuela.backend.identity.repository.RolePermissionRepository;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Component
@Transactional(readOnly = true)
public class RoleGrantCeilingPolicy {

    private static final String ASSIGN_ROLES_PERMISSION = "identity.assign_roles";
    private static final Set<String> NON_CAPABILITY_MODULES = Set.of("menu", "notice");

    private final RolePermissionRepository rolePermissionRepository;
    private final PermissionGate permissionGate;

    public RoleGrantCeilingPolicy(RolePermissionRepository rolePermissionRepository, PermissionGate permissionGate) {
        this.rolePermissionRepository = rolePermissionRepository;
        this.permissionGate = permissionGate;
    }

    public void requireRoleAssignmentPermission(String targetRole) {
        if (!permissionGate.allows(currentActor(), ASSIGN_ROLES_PERMISSION)) {
            throw new RoleNotAssignableByActorException(targetRole);
        }
    }

    public void requireWithinActorPermissions(Role target) {
        Set<String> extended = rolePermissionRepository.findCodesGrantedBeyondBase(target.getName(), NON_CAPABILITY_MODULES);
        if (!permissionGate.grantedTo(currentActor()).containsAll(extended)) {
            throw new RoleExceedsActorPermissionsException(target.getLabel());
        }
    }

    private static Authentication currentActor() {
        return SecurityContextHolder.getContext().getAuthentication();
    }
}
