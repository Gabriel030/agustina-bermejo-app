package com.red_escuela.backend.evaluation.rules;

public enum RuleInstanceKind {
    EXAM(false),
    COURSEWORK(false),
    EXAMS_AVERAGE(false),
    TOTAL_AVERAGE(false),
    ABSENCE_TOTAL(true);

    private final boolean attendance;

    RuleInstanceKind(boolean attendance) {
        this.attendance = attendance;
    }

    public boolean isAttendance() {
        return attendance;
    }
}
