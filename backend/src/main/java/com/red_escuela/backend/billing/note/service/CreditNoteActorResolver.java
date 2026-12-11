package com.red_escuela.backend.billing.note.service;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CreditNoteActorResolver {
    private static final String DIRECTOR_AUTHORITY = "ROLE_DIRECTOR";

    private final CurrentActorFinder currentActorFinder;

    public CreditNoteActorResolver(CurrentActorFinder currentActorFinder) {
        this.currentActorFinder = currentActorFinder;
    }

    public Long currentPersonId() {
        return currentActorFinder.currentPersonId();
    }

    public boolean currentActorIsDirector() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream().anyMatch(authority -> DIRECTOR_AUTHORITY.equals(authority.getAuthority()));
    }
}
