package com.red_escuela.backend.shared.module;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.shared.permission.PermissionSnapshot;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import com.red_escuela.backend.testsupport.PermissionGates;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;

class AmountsVisibilityPolicyTest {

    private static final String VIEW_AMOUNTS = "billing.view_amounts";

    private final AmountsVisibilityPolicy policy = policyGranting(Map.of(
            "ADMINISTRATIVO", Set.of(VIEW_AMOUNTS),
            "NEW_ROLE", Set.of(VIEW_AMOUNTS),
            "PRECEPTOR", Set.of("billing.read_payment_standing"),
            "OTHER_ROLE", Set.of()));

    private static AmountsVisibilityPolicy policyGranting(Map<String, Set<String>> permissionsByRole) {
        PermissionSnapshotCache cache = mock(PermissionSnapshotCache.class);
        when(cache.current()).thenReturn(new PermissionSnapshot(permissionsByRole));
        return new AmountsVisibilityPolicy(PermissionGates.withoutPersonExtensions(cache));
    }

    private static Authentication userWith(String... authorities) {
        return new TestingAuthenticationToken("1", null, Arrays.asList(authorities).toArray(new String[0]));
    }

    @Tag("D-562")
    @Test
    void givenRoleWithoutViewAmounts_whenReading_thenAmountsAreHidden() {
        assertThat(policy.hidesAmounts(HttpMethod.GET, userWith("ROLE_PRECEPTOR"))).isTrue();
        assertThat(policy.hidesAmounts(HttpMethod.GET, userWith("ROLE_OTHER_ROLE"))).isTrue();
    }

    @Test
    void givenRoleWithViewAmounts_whenReading_thenAmountsAreVisibleWithoutLookingAtTheRoleName() {
        assertThat(policy.hidesAmounts(HttpMethod.GET, userWith("ROLE_ADMINISTRATIVO"))).isFalse();
        assertThat(policy.hidesAmounts(HttpMethod.GET, userWith("ROLE_NEW_ROLE"))).isFalse();
    }

    @Test
    void givenWritesOrNoAuthentication_whenAsking_thenWritesAreNotAffectedAndAnonymousIsHidden() {
        assertThat(policy.hidesAmounts(HttpMethod.POST, userWith("ROLE_PRECEPTOR"))).isFalse();
        assertThat(policy.hidesAmounts(HttpMethod.GET, null)).isTrue();
    }
}
