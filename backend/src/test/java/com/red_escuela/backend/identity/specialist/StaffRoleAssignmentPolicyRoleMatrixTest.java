package com.red_escuela.backend.identity.specialist;

import java.util.List;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import com.red_escuela.backend.identity.api.SeededRoles;
import com.red_escuela.backend.identity.api.RoleManagementFinder;
import com.red_escuela.backend.identity.api.SeededRoleManagement;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.exception.RoleNotAssignableByActorException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StaffRoleAssignmentPolicyRoleMatrixTest {

    @ParameterizedTest
    @CsvSource({
            "DIRECTOR,ADMINISTRATIVO,true",
            "DIRECTOR,SUBDIRECTOR,true",
            "DIRECTOR,DOCENTE,false",
            "DIRECTOR,PRECEPTOR,false",
            "DIRECTOR,DIRECTOR,false",
            "DIRECTOR,PLATFORM_ADMIN,false",
            "ADMINISTRATIVO,DOCENTE,true",
            "ADMINISTRATIVO,PRECEPTOR,true",
            "ADMINISTRATIVO,ADMINISTRATIVO,false",
            "ADMINISTRATIVO,SUBDIRECTOR,false",
            "ADMINISTRATIVO,DIRECTOR,false",
            "SUBDIRECTOR,DOCENTE,true",
            "SUBDIRECTOR,PRECEPTOR,true",
            "SUBDIRECTOR,ADMINISTRATIVO,false",
            "SUBDIRECTOR,SUBDIRECTOR,false",
            "SUBDIRECTOR,DIRECTOR,false",
            "DOCENTE,DOCENTE,false",
            "DOCENTE,PRECEPTOR,false",
            "PRECEPTOR,DOCENTE,false",
            "PRECEPTOR,PRECEPTOR,false",
            "ALUMNO,DOCENTE,false",
            "PLATFORM_ADMIN,DOCENTE,false",
            "PLATFORM_ADMIN,ADMINISTRATIVO,false"
    })
    void actorRoleCanAssignTargetRoleOnlyWhenTheFixedRuleAllowsIt(String actorRole, String targetRole, boolean allowed) {
        StaffRoleAssignmentPolicy policy = policyActingAs(actorRole);

        if (allowed) {
            assertThatCode(() -> policy.requireCanAssign(targetRole)).doesNotThrowAnyException();
            assertThatCode(() -> policy.requireManageableOrNotFound(1L, List.of(targetRole))).doesNotThrowAnyException();
        } else {
            assertThatThrownBy(() -> policy.requireCanAssign(targetRole))
                    .isInstanceOf(RoleNotAssignableByActorException.class);
            assertThatThrownBy(() -> policy.requireManageableOrNotFound(1L, List.of(targetRole)))
                    .isInstanceOf(PersonNotFoundException.class);
        }
    }

    @Test
    void nullTargetRoleIsNotAssignableByAnyActor() {
        assertThatThrownBy(() -> policyActingAs("DIRECTOR").requireCanAssign(null))
                .isInstanceOf(RoleNotAssignableByActorException.class);
    }

    @ParameterizedTest
    @CsvSource({
            "DIRECTOR,DOCENTE;PRECEPTOR;ADMINISTRATIVO;SUBDIRECTOR",
            "ADMINISTRATIVO,DOCENTE;PRECEPTOR",
            "SUBDIRECTOR,DOCENTE;PRECEPTOR",
            "DOCENTE,",
            "PRECEPTOR,",
            "ALUMNO,",
            "PLATFORM_ADMIN,"
    })
    void visibleRolesForCurrentActorFollowTheFixedRule(String actorRole, String expectedRoles) {
        String[] expected = expectedRoles == null ? new String[0] : expectedRoles.split(";");

        assertThat(policyActingAs(actorRole).visibleRolesForCurrentActor()).containsExactlyInAnyOrder(expected);
    }

    @Test
    void resolveStaffRoleReturnsOnlyStaffRoles() {
        StaffRoleAssignmentPolicy policy = policyActingAs("DIRECTOR");

        assertThat(policy.resolveStaffRoles(personWithRole("DOCENTE"))).containsExactly("DOCENTE");
        assertThat(policy.resolveStaffRoles(personWithRole("PRECEPTOR"))).containsExactly("PRECEPTOR");
        assertThat(policy.resolveStaffRoles(personWithRole("ADMINISTRATIVO"))).containsExactly("ADMINISTRATIVO");
        assertThat(policy.resolveStaffRoles(personWithRole("SUBDIRECTOR"))).containsExactly("SUBDIRECTOR");
        assertThat(policy.resolveStaffRoles(personWithRole("DIRECTOR"))).isEmpty();
        assertThat(policy.resolveStaffRoles(personWithRole("ALUMNO"))).isEmpty();
    }

    private StaffRoleAssignmentPolicy policyActingAs(String roleName) {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("1", null, "ROLE_" + roleName));
        return new StaffRoleAssignmentPolicy(mock(EmailChangeRequester.class), SeededRoleManagement.finder());
    }

    private Person personWithRole(String roleName) {
        Role role = SeededRoles.role(roleName);
        Person person = new Person();
        person.getRoles().add(role);
        return person;
    }
}
