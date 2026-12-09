package com.red_escuela.backend.shared.permission;

import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ModulesStillDecidedByLegacyRoles {

    private static final Set<String> MODULES = Set.of(
            "academicstructure", "analytics", "attendance", "billing", "certificate", "document",
            "enrollment", "evaluation", "graduation", "informative_session");

    public boolean contains(String module) {
        return MODULES.contains(module);
    }
}
