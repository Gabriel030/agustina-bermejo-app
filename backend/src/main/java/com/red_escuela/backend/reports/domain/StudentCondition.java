package com.red_escuela.backend.reports.domain;

public enum StudentCondition {
    REGULAR("Regular"),
    NOT_REGULAR("No regular");

    private final String label;

    StudentCondition(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static StudentCondition of(boolean paused, boolean hasSectionFreeByAbsences) {
        return paused || hasSectionFreeByAbsences ? NOT_REGULAR : REGULAR;
    }
}
