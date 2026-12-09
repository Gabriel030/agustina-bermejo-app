package com.red_escuela.backend.architecture.fixture.permission;

import org.springframework.security.access.prepost.PreAuthorize;

public class RoleDecidingFixture {

    @PreAuthorize("hasRole('DOCENTE')")
    public void decidesByRole() {
    }

    @PreAuthorize("hasAnyAuthority('ROLE_DIRECTOR')")
    public void decidesByAuthority() {
    }

    @PreAuthorize("isAuthenticated()")
    public void onlyAuthenticates() {
    }

    @RoleMetaFixture
    public void decidesByRoleThroughMetaAnnotation() {
    }
}
