package com.red_escuela.backend.evaluation.rules;

public enum RuleOutcome {
    PROMOTES(false),
    GOES_TO_FINAL(false),
    FAILED(false),
    IN_PROGRESS(false),
    REGULAR(true),
    REGULAR_NO_PROMOTION(true),
    REINCORPORATES(true),
    RETAKES(true),
    FREE(true);

    private final boolean attendance;

    RuleOutcome(boolean attendance) {
        this.attendance = attendance;
    }

    public boolean isAttendance() {
        return attendance;
    }
}
