package com.red_escuela.backend.reports.domain;

import java.util.Locale;

public enum StudentConditionFilter {
    REGULAR,
    NOT_REGULAR,
    ALL;

    public static StudentConditionFilter parse(String value) {
        return value == null || value.isBlank() ? REGULAR : valueOf(value.trim().toUpperCase(Locale.ROOT));
    }

    public boolean accepts(StudentCondition condition) {
        return switch (this) {
            case REGULAR -> condition == StudentCondition.REGULAR;
            case NOT_REGULAR -> condition == StudentCondition.NOT_REGULAR;
            case ALL -> true;
        };
    }
}
