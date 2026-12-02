package com.red_escuela.backend.identity.policy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class StaffVisibilityPolicyTest {

    @ParameterizedTest
    @CsvSource({
            "DIRECTOR,DOCENTE,true",
            "DIRECTOR,PRECEPTOR,true",
            "DIRECTOR,ADMINISTRATIVO,true",
            "DIRECTOR,SUBDIRECTOR,true",
            "DIRECTOR,DIRECTOR,false",
            "DIRECTOR,ALUMNO,false",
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
            "DOCENTE,ADMINISTRATIVO,false",
            "PRECEPTOR,DOCENTE,false",
            "PRECEPTOR,PRECEPTOR,false",
            "ALUMNO,DOCENTE,false",
            "PLATFORM_ADMIN,DOCENTE,false",
            "PLATFORM_ADMIN,DIRECTOR,false"
    })
    void actorRoleSeesTargetRoleOnlyWhenTheFixedRuleAllowsIt(String actorRole, String targetRole, boolean expected) {
        assertThat(StaffVisibilityPolicy.canView(List.of(actorRole), List.of(targetRole))).isEqualTo(expected);
    }

    @Test
    void visibleRolesPerActorRoleAreFixed() {
        assertThat(StaffVisibilityPolicy.visibleRoles(List.of("DIRECTOR")))
                .containsExactlyInAnyOrder("DOCENTE", "PRECEPTOR", "ADMINISTRATIVO", "SUBDIRECTOR");
        assertThat(StaffVisibilityPolicy.visibleRoles(List.of("ADMINISTRATIVO")))
                .containsExactlyInAnyOrder("DOCENTE", "PRECEPTOR");
        assertThat(StaffVisibilityPolicy.visibleRoles(List.of("SUBDIRECTOR")))
                .containsExactlyInAnyOrder("DOCENTE", "PRECEPTOR");
        assertThat(StaffVisibilityPolicy.visibleRoles(List.of("DOCENTE"))).isEmpty();
        assertThat(StaffVisibilityPolicy.visibleRoles(List.of("PRECEPTOR"))).isEmpty();
        assertThat(StaffVisibilityPolicy.visibleRoles(List.of("ALUMNO"))).isEmpty();
        assertThat(StaffVisibilityPolicy.visibleRoles(List.of())).isEmpty();
    }

    @Test
    void visibilityIsTheUnionOfTheActorRoles() {
        assertThat(StaffVisibilityPolicy.visibleRoles(List.of("DOCENTE", "ADMINISTRATIVO")))
                .isEqualTo(Set.of("DOCENTE", "PRECEPTOR"));
        assertThat(StaffVisibilityPolicy.canView(List.of("ADMINISTRATIVO"), List.of("SUBDIRECTOR", "DOCENTE"))).isTrue();
        assertThat(StaffVisibilityPolicy.canView(List.of("ADMINISTRATIVO"), List.of())).isFalse();
    }
}
