package com.red_escuela.backend.security;

import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.method.HandlerMethod;

import static org.assertj.core.api.Assertions.assertThat;

class LegacyRolesParityScopeTest {

    static class Probe {

        @RequiresPermission(code = "probe.read", legacyRoles = "ROLE_DOCENTE")
        void withLegacyRoles() {
        }

        @RequiresPermission(code = "probe.read")
        void withoutLegacyRoles() {
        }

        @PreAuthorize("hasRole('ALUMNO') or @permissionGate.allows(authentication, 'probe.read')")
        void mixedFixedRoleAndGate() {
        }

        @PreAuthorize("hasRole('ALUMNO')")
        void fixedRoleOnly() {
        }

        void unprotected() {
        }
    }

    private static boolean scoped(String method) throws NoSuchMethodException {
        return LegacyRolesParityScope.comparesLegacyAgainstEnforce(new HandlerMethod(new Probe(), Probe.class.getDeclaredMethod(method)));
    }

    @Test
    void onlyHandlersStillCarryingLegacyRolesOrDecidedWithoutTheGateAreCompared() throws NoSuchMethodException {
        assertThat(scoped("withLegacyRoles")).isTrue();
        assertThat(scoped("withoutLegacyRoles")).isFalse();
        assertThat(scoped("mixedFixedRoleAndGate")).isFalse();
        assertThat(scoped("fixedRoleOnly")).isTrue();
        assertThat(scoped("unprotected")).isTrue();
    }
}
