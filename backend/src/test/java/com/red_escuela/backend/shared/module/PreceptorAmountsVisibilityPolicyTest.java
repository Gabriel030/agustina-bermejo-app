package com.red_escuela.backend.shared.module;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;

class PreceptorAmountsVisibilityPolicyTest {

    private final PreceptorAmountsVisibilityPolicy policy = new PreceptorAmountsVisibilityPolicy();

    private static Authentication userWith(String... authorities) {
        return new TestingAuthenticationToken("1", null, Arrays.asList(authorities).toArray(new String[0]));
    }

    @Tag("D-562")
    @Test
    void preceptorReadsHideAmounts() {
        assertThat(policy.hidesAmounts(HttpMethod.GET, userWith("ROLE_PRECEPTOR"))).isTrue();
    }

    @Test
    void preceptorWithTeacherOrStudentRoleStillHidesAmounts() {
        assertThat(policy.hidesAmounts(HttpMethod.GET, userWith("ROLE_PRECEPTOR", "ROLE_DOCENTE"))).isTrue();
        assertThat(policy.hidesAmounts(HttpMethod.GET, userWith("ROLE_PRECEPTOR", "ROLE_ALUMNO"))).isTrue();
    }

    @Test
    void permissionAuthoritiesDoNotChangeTheDecision() {
        assertThat(policy.hidesAmounts(HttpMethod.GET, userWith("ROLE_PRECEPTOR", "billing.read_prices"))).isTrue();
    }

    @Test
    void preceptorWhoIsAlsoDirectionOrAdministrationKeepsAmounts() {
        assertThat(policy.hidesAmounts(HttpMethod.GET, userWith("ROLE_PRECEPTOR", "ROLE_ADMINISTRATIVO"))).isFalse();
        assertThat(policy.hidesAmounts(HttpMethod.GET, userWith("ROLE_PRECEPTOR", "ROLE_SUBDIRECTOR"))).isFalse();
        assertThat(policy.hidesAmounts(HttpMethod.GET, userWith("ROLE_PRECEPTOR", "ROLE_DIRECTOR"))).isFalse();
    }

    @Test
    void nonPreceptorRolesKeepAmounts() {
        assertThat(policy.hidesAmounts(HttpMethod.GET, userWith("ROLE_ADMINISTRATIVO"))).isFalse();
        assertThat(policy.hidesAmounts(HttpMethod.GET, userWith("ROLE_DIRECTOR"))).isFalse();
        assertThat(policy.hidesAmounts(HttpMethod.GET, userWith("ROLE_ALUMNO"))).isFalse();
    }

    @Test
    void writesAndAnonymousAreNotAffected() {
        assertThat(policy.hidesAmounts(HttpMethod.POST, userWith("ROLE_PRECEPTOR"))).isFalse();
        assertThat(policy.hidesAmounts(HttpMethod.GET, null)).isFalse();
    }
}
