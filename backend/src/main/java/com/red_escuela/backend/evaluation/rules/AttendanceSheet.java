package com.red_escuela.backend.evaluation.rules;

import com.red_escuela.backend.shared.domain.Percentage;

public record AttendanceSheet(Percentage absencePercent, boolean reinstated) {

    public Percentage valueOf(RuleInstanceKind kind) {
        return switch (kind) {
            case ABSENCE_TOTAL -> absencePercent;
            case EXAM, COURSEWORK, EXAMS_AVERAGE, TOTAL_AVERAGE -> throw new IllegalArgumentException(kind.name());
        };
    }
}
