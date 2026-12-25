package com.red_escuela.backend.billing.discount.service;

import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Component;

@Component
public class DiscountActorResolver {
    private final CurrentActorFinder currentActorFinder;
    private final BillingActorResolver billingActorResolver;

    public DiscountActorResolver(CurrentActorFinder currentActorFinder, BillingActorResolver billingActorResolver) {
        this.currentActorFinder = currentActorFinder;
        this.billingActorResolver = billingActorResolver;
    }

    public Long currentPersonId() {
        return currentActorFinder.currentPersonId();
    }

    public boolean currentActorAppliesAdjustmentsWithoutApproval() {
        return billingActorResolver.currentActorAppliesAdjustmentsWithoutApproval();
    }
}
