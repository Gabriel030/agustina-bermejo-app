package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.domain.statemachine.StatusChangeActor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class PaymentActorResolver {
    private static final String DIRECTOR_AUTHORITY = "ROLE_DIRECTOR";

    private final CurrentActorFinder currentActorFinder;
    private final BillingActorResolver billingActorResolver;

    public PaymentActorResolver(CurrentActorFinder currentActorFinder, BillingActorResolver billingActorResolver) {
        this.currentActorFinder = currentActorFinder;
        this.billingActorResolver = billingActorResolver;
    }

    public StatusChangeActor currentPersonAsActor() {
        return StatusChangeActor.ofPerson(currentActorFinder.currentPersonId());
    }

    public boolean currentActorIsDirectorOrSubdirector() {
        return billingActorResolver.currentActorIsDirectorOrSubdirector();
    }

    public boolean currentActorIsDirector() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream().anyMatch(authority -> DIRECTOR_AUTHORITY.equals(authority.getAuthority()));
    }
}
