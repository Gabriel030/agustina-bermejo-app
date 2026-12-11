package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.domain.statemachine.StatusChangeActor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class PaymentActorResolver {
    private static final String DIRECTOR_AUTHORITY = "ROLE_DIRECTOR";

    private final CurrentActorFinder currentActorFinder;

    public PaymentActorResolver(CurrentActorFinder currentActorFinder) {
        this.currentActorFinder = currentActorFinder;
    }

    public StatusChangeActor currentPersonAsActor() {
        return StatusChangeActor.ofPerson(currentActorFinder.currentPersonId());
    }

    public boolean currentActorIsDirector() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream().anyMatch(authority -> DIRECTOR_AUTHORITY.equals(authority.getAuthority()));
    }
}
