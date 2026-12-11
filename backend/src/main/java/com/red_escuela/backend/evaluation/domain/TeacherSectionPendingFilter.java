package com.red_escuela.backend.evaluation.domain;

public enum TeacherSectionPendingFilter {
    ATTENTION,
    LATE,
    REJECTED,
    GRADES_UNPUBLISHED,
    ATTENDANCE_PENDING,
    AWAITING_DIRECTION,
    UP_TO_DATE;

    public boolean accepts(TeacherSectionPendingKind kind) {
        return this == ATTENTION ? kind.requiresAttention() : name().equals(kind.name());
    }
}
