package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.api.SeededRoles;
import com.red_escuela.backend.identity.api.RoleManagementFinder;
import com.red_escuela.backend.identity.api.SeededRoleManagement;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.RoleNotAssignableByActorException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StaffRoleAssignmentPolicyPlatformAdminTest {

    @Test
    void directorCannotGrantPlatformAdmin() {
        assertThatThrownBy(() -> policyActingAs("DIRECTOR").requireCanAssign("PLATFORM_ADMIN"))
                .isInstanceOf(RoleNotAssignableByActorException.class);
    }

    @Test
    void administrativeCannotGrantPlatformAdmin() {
        assertThatThrownBy(() -> policyActingAs("ADMINISTRATIVO").requireCanAssign("PLATFORM_ADMIN"))
                .isInstanceOf(RoleNotAssignableByActorException.class);
    }

    @Test
    void platformAdminCannotGrantPlatformAdminEither() {
        assertThatThrownBy(() -> policyActingAs("PLATFORM_ADMIN").requireCanAssign("PLATFORM_ADMIN"))
                .isInstanceOf(RoleNotAssignableByActorException.class);
    }

    @Test
    void platformAdminIsNeitherStaffNorVisibleToDirector() {
        assertThat(SeededRoles.role("PLATFORM_ADMIN").isAssignableStaff()).isFalse();
        assertThat(policyActingAs("DIRECTOR").visibleRolesForCurrentActor()).doesNotContain("PLATFORM_ADMIN");
    }

    private StaffRoleAssignmentPolicy policyActingAs(String roleName) {
        Role role = SeededRoles.role(roleName);
        Person actor = new Person();
        actor.getRoles().add(role);
        CurrentPersonService currentPersonService = mock(CurrentPersonService.class);
        when(currentPersonService.resolveCurrentPerson()).thenReturn(actor);
        return new StaffRoleAssignmentPolicy(currentPersonService,
                org.mockito.Mockito.mock(com.red_escuela.backend.identity.specialist.EmailChangeRequester.class),
                SeededRoleManagement.finder());
    }
}
