package com.red_escuela.backend.enrollment.policy;

public enum TransitionCourseStatus {
    NOT_STARTED,
    IN_PROGRESS,
    REGULAR_FINAL_PENDING,
    REGULARITY_EXPIRED,
    ATTEMPTS_EXHAUSTED,
    APPROVED;

    public boolean needsToBeTakenAgain() {
        return this == NOT_STARTED || this == REGULARITY_EXPIRED || this == ATTEMPTS_EXHAUSTED;
    }
}
