package com.red_escuela.backend.enrollment.policy;

import java.util.Collection;
import java.util.Set;

public final class ProspectAssigneePolicy {

    private static final Set<String> ELIGIBLE_ROLES = Set.of("PRECEPTOR", "ADMINISTRATIVO", "SUBDIRECTOR", "DIRECTOR");

    private ProspectAssigneePolicy() {
    }

    public static boolean canBeAssigned(Collection<String> roleNames) {
        return roleNames.stream().anyMatch(ELIGIBLE_ROLES::contains);
    }
}
