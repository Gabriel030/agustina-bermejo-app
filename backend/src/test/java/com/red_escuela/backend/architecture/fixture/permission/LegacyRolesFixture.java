package com.red_escuela.backend.architecture.fixture.permission;

import com.red_escuela.backend.shared.permission.PermissionGate;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.security.core.Authentication;

public class LegacyRolesFixture {

    private final PermissionGate permissionGate;

    public LegacyRolesFixture(PermissionGate permissionGate) {
        this.permissionGate = permissionGate;
    }

    @RequiresPermission(code = "fixture.read", legacyRoles = "ROLE_DOCENTE")
    public void carriesLegacyRoles() {
    }

    @RequiresPermission(code = "fixture.write")
    public void carriesNoLegacyRoles() {
    }

    public boolean callsGateWithLegacyRoles(Authentication authentication) {
        return permissionGate.allows(authentication, "fixture.read", "ROLE_DOCENTE");
    }

    public boolean callsGateWithoutLegacyRoles(Authentication authentication) {
        return permissionGate.allows(authentication, "fixture.read");
    }
}
