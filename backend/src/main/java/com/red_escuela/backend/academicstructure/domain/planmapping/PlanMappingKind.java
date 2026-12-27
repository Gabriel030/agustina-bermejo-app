package com.red_escuela.backend.academicstructure.domain.planmapping;

import org.springframework.modulith.NamedInterface;

@NamedInterface("model")
public enum PlanMappingKind {
    SAME,
    EQUIVALENT,
    REPLACED,
    REMOVED,
    ADDED;

    public boolean hasOriginAndDestination() {
        return this != REMOVED && this != ADDED;
    }

    public boolean carriesApproval() {
        return this == SAME || this == EQUIVALENT;
    }
}
