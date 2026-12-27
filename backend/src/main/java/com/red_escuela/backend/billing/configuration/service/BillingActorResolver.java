package com.red_escuela.backend.billing.configuration.service;

import com.red_escuela.backend.billing.operation.DirectApplicationPermission;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class BillingActorResolver {
    private final CurrentActorFinder currentActorFinder;
    private final PermissionGate permissionGate;

    public BillingActorResolver(CurrentActorFinder currentActorFinder, PermissionGate permissionGate) {
        this.currentActorFinder = currentActorFinder;
        this.permissionGate = permissionGate;
    }

    public Long currentPersonId() {
        return currentActorFinder.currentPersonId();
    }

    public Long currentPersonIdOr(Long fallbackPersonId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null || !authentication.isAuthenticated() ? fallbackPersonId : currentPersonId();
    }

    public boolean currentActorAppliesPricingAndConfigurationWithoutApproval() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return permissionGate.allows(authentication, DirectApplicationPermission.PRICING_AND_CONFIGURATION.code());
    }

    public boolean currentActorAppliesAdjustmentsWithoutApproval() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return permissionGate.allows(authentication, DirectApplicationPermission.ADJUSTMENTS.code());
    }

    public boolean currentActorAppliesRefundsAndDebtBlocksWithoutApproval() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return permissionGate.allows(authentication, DirectApplicationPermission.REFUNDS_AND_DEBT_BLOCKS.code());
    }

    public boolean currentActorMayRegisterBackdatedCashPayments() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return permissionGate.allows(authentication, DirectApplicationPermission.BACKDATED_CASH_PAYMENT.code());
    }
}
