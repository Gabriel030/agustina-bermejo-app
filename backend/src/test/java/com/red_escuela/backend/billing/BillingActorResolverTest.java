package com.red_escuela.backend.billing;

import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import com.red_escuela.backend.billing.operation.DirectApplicationPermission;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BillingActorResolverTest {
    private final PermissionGate permissionGate = mock(PermissionGate.class);
    private final BillingActorResolver resolver = new BillingActorResolver(mock(CurrentActorFinder.class), permissionGate);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void givenCallerWithThePermission_whenAskingIfPricingAndConfigurationApplyWithoutApproval_thenIsTrue() {
        Authentication caller = callerAs("ROLE_ADMINISTRATIVO");
        when(permissionGate.allows(caller, DirectApplicationPermission.PRICING_AND_CONFIGURATION.code())).thenReturn(true);

        assertThat(resolver.currentActorAppliesPricingAndConfigurationWithoutApproval()).isTrue();
    }

    @Test
    void givenDirectorWithoutThePermission_whenAskingIfPricingAndConfigurationApplyWithoutApproval_thenIsFalse() {
        callerAs("ROLE_DIRECTOR");
        when(permissionGate.allows(any(), eq(DirectApplicationPermission.PRICING_AND_CONFIGURATION.code()))).thenReturn(false);

        assertThat(resolver.currentActorAppliesPricingAndConfigurationWithoutApproval()).isFalse();
    }

    @Test
    void givenNoAuthentication_whenAskingIfPricingAndConfigurationApplyWithoutApproval_thenIsFalse() {
        assertThat(resolver.currentActorAppliesPricingAndConfigurationWithoutApproval()).isFalse();
    }

    @Test
    void givenCallerWithThePermission_whenAskingIfAdjustmentsApplyWithoutApproval_thenIsTrue() {
        Authentication caller = callerAs("ROLE_PRECEPTOR");
        when(permissionGate.allows(caller, DirectApplicationPermission.ADJUSTMENTS.code())).thenReturn(true);

        assertThat(resolver.currentActorAppliesAdjustmentsWithoutApproval()).isTrue();
    }

    @Test
    void givenDirectorWithoutThePermission_whenAskingIfAdjustmentsApplyWithoutApproval_thenIsFalse() {
        callerAs("ROLE_DIRECTOR");

        assertThat(resolver.currentActorAppliesAdjustmentsWithoutApproval()).isFalse();
    }

    @Test
    void givenNoAuthentication_whenAskingIfAdjustmentsApplyWithoutApproval_thenIsFalse() {
        assertThat(resolver.currentActorAppliesAdjustmentsWithoutApproval()).isFalse();
    }

    @Test
    void givenCallerWithThePermission_whenAskingIfRefundsAndDebtBlocksApplyWithoutApproval_thenIsTrue() {
        Authentication caller = callerAs("ROLE_ADMINISTRATIVO");
        when(permissionGate.allows(caller, DirectApplicationPermission.REFUNDS_AND_DEBT_BLOCKS.code())).thenReturn(true);

        assertThat(resolver.currentActorAppliesRefundsAndDebtBlocksWithoutApproval()).isTrue();
    }

    @Test
    void givenDirectorWithoutThePermission_whenAskingIfRefundsAndDebtBlocksApplyWithoutApproval_thenIsFalse() {
        callerAs("ROLE_DIRECTOR");

        assertThat(resolver.currentActorAppliesRefundsAndDebtBlocksWithoutApproval()).isFalse();
    }

    @Test
    void givenCallerWithTheBackdatingPermission_whenAskingIfMayRegisterBackdatedCashPayments_thenIsTrue() {
        Authentication caller = callerAs("ROLE_ADMINISTRATIVO");
        when(permissionGate.allows(caller, DirectApplicationPermission.BACKDATED_CASH_PAYMENT.code())).thenReturn(true);

        assertThat(resolver.currentActorMayRegisterBackdatedCashPayments()).isTrue();
    }

    @Test
    void givenSubdirectorWithoutTheBackdatingPermission_whenAskingIfMayRegisterBackdatedCashPayments_thenIsFalse() {
        callerAs("ROLE_SUBDIRECTOR");
        when(permissionGate.allows(any(), eq(DirectApplicationPermission.REFUNDS_AND_DEBT_BLOCKS.code()))).thenReturn(true);

        assertThat(resolver.currentActorMayRegisterBackdatedCashPayments()).isFalse();
    }

    @Test
    void givenNoAuthentication_whenAskingIfMayRegisterBackdatedCashPayments_thenIsFalse() {
        assertThat(resolver.currentActorMayRegisterBackdatedCashPayments()).isFalse();
    }

    private static Authentication callerAs(String authority) {
        Authentication authentication = new UsernamePasswordAuthenticationToken("1", "n/a", AuthorityUtils.createAuthorityList(authority));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        return authentication;
    }
}
