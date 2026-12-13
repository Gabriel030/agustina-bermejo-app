package com.red_escuela.backend.billing.configuration.service;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class BillingActorResolver {
    private static final String DIRECTOR_AUTHORITY = "ROLE_DIRECTOR";
    private static final String SUBDIRECTOR_AUTHORITY = "ROLE_SUBDIRECTOR";

    private final CurrentActorFinder currentActorFinder;

    public BillingActorResolver(CurrentActorFinder currentActorFinder) {
        this.currentActorFinder = currentActorFinder;
    }

    public Long currentPersonId() {
        return currentActorFinder.currentPersonId();
    }

    public Long currentPersonIdOr(Long fallbackPersonId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null || !authentication.isAuthenticated() ? fallbackPersonId : currentPersonId();
    }

    public boolean currentActorIsDirector() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream().anyMatch(authority -> DIRECTOR_AUTHORITY.equals(authority.getAuthority()));
    }

    public boolean currentActorIsDirectorOrSubdirector() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> DIRECTOR_AUTHORITY.equals(authority.getAuthority()) || SUBDIRECTOR_AUTHORITY.equals(authority.getAuthority()));
    }
}
