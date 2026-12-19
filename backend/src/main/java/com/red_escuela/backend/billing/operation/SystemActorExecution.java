package com.red_escuela.backend.billing.operation;

import com.red_escuela.backend.identity.api.SystemBillingPersonFinder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Supplier;

@Component
public class SystemActorExecution {
    private final SystemBillingPersonFinder systemPersonFinder;

    public SystemActorExecution(SystemBillingPersonFinder systemPersonFinder) {
        this.systemPersonFinder = systemPersonFinder;
    }

    public Long systemPersonId() {
        return systemPersonFinder.systemBillingPersonId();
    }

    public <T> T callAsSystem(Supplier<T> action) {
        SecurityContext previous = SecurityContextHolder.getContext();
        SecurityContext system = SecurityContextHolder.createEmptyContext();
        system.setAuthentication(new UsernamePasswordAuthenticationToken(String.valueOf(systemPersonId()), null, List.of()));
        SecurityContextHolder.setContext(system);
        try {
            return action.get();
        } finally {
            SecurityContextHolder.setContext(previous);
        }
    }
}
