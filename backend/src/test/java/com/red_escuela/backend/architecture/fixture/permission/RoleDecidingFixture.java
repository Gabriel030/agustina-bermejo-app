package com.red_escuela.backend.architecture.fixture.permission;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;

public class RoleDecidingFixture {

    @GetMapping("/me/fixture")
    @PreAuthorize("hasRole('DOCENTE')")
    public void keepsDocenteFixedInSelfService() {
    }

    @GetMapping("/me/fixture-mixed")
    @PreAuthorize("hasRole('DOCENTE') or hasRole('DIRECTOR')")
    public void mixesDocenteWithGridRoleInSelfService() {
    }

    @GetMapping({"/me/fixture-multi", "/admin/fixture-multi"})
    @PreAuthorize("hasRole('DOCENTE')")
    public void mixesSelfServiceAndOtherPathsInTheSameMapping() {
    }

    @GetMapping("/fixture")
    @PreAuthorize("hasRole('DOCENTE')")
    public void decidesByDocenteOutsideSelfService() {
    }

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
