package com.red_escuela.backend.academicstructure.domain.planmapping;

public enum PlanMappingKind {
    SAME,
    EQUIVALENT,
    REPLACED,
    REMOVED,
    ADDED;

    public boolean carriesApproval() {
        return this == SAME || this == EQUIVALENT;
    }
}
