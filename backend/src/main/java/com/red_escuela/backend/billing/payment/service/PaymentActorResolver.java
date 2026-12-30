package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.domain.statemachine.StatusChangeActor;
import org.springframework.stereotype.Component;

@Component
public class PaymentActorResolver {
    private final CurrentActorFinder currentActorFinder;
    private final BillingActorResolver billingActorResolver;

    public PaymentActorResolver(CurrentActorFinder currentActorFinder, BillingActorResolver billingActorResolver) {
        this.currentActorFinder = currentActorFinder;
        this.billingActorResolver = billingActorResolver;
    }

    public StatusChangeActor currentPersonAsActor() {
        return StatusChangeActor.ofPerson(currentActorFinder.currentPersonId());
    }

    public boolean currentActorAppliesRefundsWithoutApproval() {
        return billingActorResolver.currentActorAppliesRefundsAndDebtBlocksWithoutApproval();
    }

    public boolean currentActorMayRegisterBackdatedCashPayments() {
        return billingActorResolver.currentActorMayRegisterBackdatedCashPayments();
    }
}
