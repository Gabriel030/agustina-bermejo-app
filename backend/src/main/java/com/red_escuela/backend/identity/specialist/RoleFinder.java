package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.RoleNotFoundException;
import com.red_escuela.backend.identity.exception.SystemRoleNotEditableException;
import org.springframework.stereotype.Component;

@Component
public class RoleFinder {
    private final PermissionGridRoles gridRoles;

    public RoleFinder(PermissionGridRoles gridRoles) {
        this.gridRoles = gridRoles;
    }

    public Role findByCode(String code) {
        Role role = gridRoles.byName().get(code);
        if (role == null) {
            throw new RoleNotFoundException(code);
        }
        return role;
    }

    public Role findCustomizableByCode(String code) {
        Role role = findByCode(code);
        if (role.isSystem()) {
            throw new SystemRoleNotEditableException(code);
        }
        return role;
    }
}
