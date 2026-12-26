package com.red_escuela.backend.academicstructure.domain;

public enum PlanCorrectionType {
    REMOVE_PREREQUISITE(false),
    ADD_PREREQUISITE(true),
    REMOVE_COREQUISITE(false),
    ADD_COREQUISITE(true),
    UPDATE_SUBJECT(true),
    ADD_SUBJECT(true),
    DEACTIVATE_SUBJECT(false);

    private final boolean hardens;

    PlanCorrectionType(boolean hardens) {
        this.hardens = hardens;
    }

    public boolean hardens() {
        return hardens;
    }
}
