package com.red_escuela.backend.shared.permission;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RoleInheritanceTest {

    @Test
    void subdirectorInheritsAdministrative() {
        assertThat(RoleInheritance.inheritedBy("SUBDIRECTOR")).containsExactly("ADMINISTRATIVO");
    }

    @Test
    void administrativeIsInheritedBySubdirector() {
        assertThat(RoleInheritance.inheritors("ADMINISTRATIVO")).containsExactly("SUBDIRECTOR");
    }

    @Test
    void subdirectorHasNoInheritors() {
        assertThat(RoleInheritance.inheritors("SUBDIRECTOR")).isEmpty();
    }

    @Test
    void withoutInheritedRolesDropsAdministrativeWhenSubdirectorIsPresent() {
        assertThat(RoleInheritance.withoutInheritedRoles(List.of("ADMINISTRATIVO", "SUBDIRECTOR"))).containsExactly("SUBDIRECTOR");
    }

    @Test
    void withoutInheritedRolesKeepsAdministrativeWhenAlone() {
        assertThat(RoleInheritance.withoutInheritedRoles(List.of("ADMINISTRATIVO"))).containsExactly("ADMINISTRATIVO");
    }
}
