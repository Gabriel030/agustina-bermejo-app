package com.red_escuela.backend.billing.configuration.service;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.permission.AuthenticatedRoles;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class BillingActorResolver {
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

    public boolean currentActorIsDirectorOrSubdirector() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && (AuthenticatedRoles.has(authentication, "DIRECTOR") || AuthenticatedRoles.has(authentication, "SUBDIRECTOR"));
    }
}
