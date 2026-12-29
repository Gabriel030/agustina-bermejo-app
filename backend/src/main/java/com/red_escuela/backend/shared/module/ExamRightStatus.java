package com.red_escuela.backend.shared.module;

public enum ExamRightStatus {
    NOT_APPLICABLE,
    FREE,
    PERIOD_EXPIRED,
    NO_LONGER_PAYS_TUITION,
    ALWAYS_CHARGED;

    public boolean isCharged() {
        return this == PERIOD_EXPIRED || this == NO_LONGER_PAYS_TUITION || this == ALWAYS_CHARGED;
    }
}
