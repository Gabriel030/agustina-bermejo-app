package com.red_escuela.backend.evaluation.domain;

public enum TeacherSectionPendingKind {
    LATE,
    REJECTED,
    GRADES_UNPUBLISHED,
    ATTENDANCE_PENDING,
    AWAITING_DIRECTION,
    UP_TO_DATE;

    public boolean requiresAttention() {
        return ordinal() <= ATTENDANCE_PENDING.ordinal();
    }
}
