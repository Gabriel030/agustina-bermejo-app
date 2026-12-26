package com.red_escuela.backend.academicstructure.domain;

import org.springframework.modulith.NamedInterface;

@NamedInterface("model")
public enum RequirementType {
    APPROVED,
    PASSED_COURSEWORK,
    NOT_REQUIRED;

    public boolean isAtLeastAsDemandingAs(RequirementType other) {
        return demand() >= other.demand();
    }

    private int demand() {
        return switch (this) {
            case NOT_REQUIRED -> 0;
            case PASSED_COURSEWORK -> 1;
            case APPROVED -> 2;
        };
    }
}
