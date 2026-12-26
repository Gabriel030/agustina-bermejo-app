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
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;

class CatalogPriceVisibilityPolicyTest {

    private static final String VIEW_PRICES = "catalog.view_prices_when_billing_off";

    private static Authentication userWith(String... authorities) {
        return new TestingAuthenticationToken("1", null, Arrays.asList(authorities).toArray(new String[0]));
    }

    private static CatalogPriceVisibilityPolicy policyWith(BillingMode mode) {
        PermissionSnapshotCache cache = mock(PermissionSnapshotCache.class);
        when(cache.current()).thenReturn(new PermissionSnapshot(Map.of(
                "ADMINISTRATIVO", Set.of(VIEW_PRICES),
                "NEW_ROLE", Set.of(VIEW_PRICES),
                "ALUMNO", Set.of())));
        return new CatalogPriceVisibilityPolicy(() -> mode, PermissionGates.withoutPersonExtensions(cache));
    }

    @Test
    void billingOffHidesPricesOnReadsWithoutThePermission() {
        assertThat(policyWith(BillingMode.OFF).hidesPrices(HttpMethod.GET, userWith("ROLE_ALUMNO"))).isTrue();
    }

    @Test
    void billingOffHidesPricesOnAnonymousReads() {
        assertThat(policyWith(BillingMode.OFF).hidesPrices(HttpMethod.GET, null)).isTrue();
    }

    @Test
    void billingOffKeepsPricesForAnyRoleWithThePermissionWithoutLookingAtTheRoleName() {
        CatalogPriceVisibilityPolicy policy = policyWith(BillingMode.OFF);

        assertThat(policy.hidesPrices(HttpMethod.GET, userWith("ROLE_ADMINISTRATIVO"))).isFalse();
        assertThat(policy.hidesPrices(HttpMethod.GET, userWith("ROLE_NEW_ROLE"))).isFalse();
    }

    @Test
    void billingOffKeepsPricesOnWrites() {
        CatalogPriceVisibilityPolicy policy = policyWith(BillingMode.OFF);

        assertThat(policy.hidesPrices(HttpMethod.POST, userWith("ROLE_ALUMNO"))).isFalse();
        assertThat(policy.hidesPrices(HttpMethod.PUT, userWith("ROLE_ALUMNO"))).isFalse();
    }

    @Test
    void billingEnabledNeverHidesPrices() {
        assertThat(policyWith(BillingMode.MIRROR).hidesPrices(HttpMethod.GET, userWith("ROLE_ALUMNO"))).isFalse();
        assertThat(policyWith(BillingMode.FULL).hidesPrices(HttpMethod.GET, userWith("ROLE_ALUMNO"))).isFalse();
    }
}
