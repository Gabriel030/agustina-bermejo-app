package com.red_escuela.backend.architecture.fixture.permission;

import org.springframework.security.access.prepost.PreAuthorize;

public class RoleDecidingFixture {

    @PreAuthorize("hasRole('DOCENTE')")
    public void decidesByRole() {
    }

    @PreAuthorize("hasAnyAuthority('ROLE_DIRECTOR')")
    public void decidesByAuthority() {
    }

    @PreAuthorize("hasRole('ALUMNO') or hasRole('PLATFORM_ADMIN') or @permissionGate.allows(authentication, 'fixture.read')")
    public void keepsFixedRolesOutsideTheGrid() {
    }

    @PreAuthorize("hasRole('ALUMNO') or hasRole('DIRECTOR')")
    public void mixesFixedRoleWithGridRole() {
    }

    @PreAuthorize("isAuthenticated()")
    public void onlyAuthenticates() {
    }

    @RoleMetaFixture
    public void decidesByRoleThroughMetaAnnotation() {
    }
}
