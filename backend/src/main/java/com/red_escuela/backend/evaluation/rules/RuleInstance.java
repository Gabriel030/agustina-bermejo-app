package com.red_escuela.backend.evaluation.rules;

public record RuleInstance(RuleInstanceKind kind, int number) {

    public static RuleInstance exam(int number) {
        return new RuleInstance(RuleInstanceKind.EXAM, number);
    }

    public static RuleInstance coursework(int number) {
        return new RuleInstance(RuleInstanceKind.COURSEWORK, number);
    }

    public static RuleInstance examsAverage() {
        return new RuleInstance(RuleInstanceKind.EXAMS_AVERAGE, 0);
    }

    public static RuleInstance absenceTotal() {
        return new RuleInstance(RuleInstanceKind.ABSENCE_TOTAL, 0);
    }

    public static RuleInstance totalAverage() {
        return new RuleInstance(RuleInstanceKind.TOTAL_AVERAGE, 0);
    }

    public String label() {
        return switch (kind) {
            case EXAM -> "Parcial " + number;
            case COURSEWORK -> "Trabajo práctico " + number;
            case EXAMS_AVERAGE -> "Promedio de parciales";
            case TOTAL_AVERAGE -> "Promedio total";
            case ABSENCE_TOTAL -> "Inasistencia total";
        };
    }

    public boolean isBase() {
        return kind == RuleInstanceKind.EXAM || kind == RuleInstanceKind.COURSEWORK;
    }
}
