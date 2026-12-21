package com.red_escuela.backend.academicstructure.domain.planmapping;

import java.util.Map;

public enum PlanSubjectField {
    YEAR("el año", PrecheckWarningCode.SUBJECT_YEAR_CHANGED, Map.of()),
    TERM("el período de cursada", PrecheckWarningCode.SUBJECT_TERM_CHANGED,
            Map.of("FIRST", "1.º cuatrimestre", "SECOND", "2.º cuatrimestre", "ANNUAL", "anual")),
    RECURRENCE("el régimen", PrecheckWarningCode.SUBJECT_RECURRENCE_CHANGED,
            Map.of("PROMOTIONAL", "promocional", "ANNUAL", "anual")),
    CREDITS("los créditos", PrecheckWarningCode.SUBJECT_CREDITS_CHANGED, Map.of()),
    CATEGORY("la categoría", PrecheckWarningCode.SUBJECT_CATEGORY_CHANGED,
            Map.of("MANDATORY", "obligatoria", "ADDITIONAL_MANDATORY", "obligatoria adicional", "ELECTIVE", "electiva"));

    private final String label;
    private final PrecheckWarningCode warningCode;
    private final Map<String, String> valueLabels;

    PlanSubjectField(String label, PrecheckWarningCode warningCode, Map<String, String> valueLabels) {
        this.label = label;
        this.warningCode = warningCode;
        this.valueLabels = valueLabels;
    }

    public String label() {
        return label;
    }

    public PrecheckWarningCode warningCode() {
        return warningCode;
    }

    public String describe(String value) {
        if (value == null) {
            return "sin definir";
        }
        String described = valueLabels.getOrDefault(value, value);
        return this == YEAR ? described + ".º" : described;
    }
}
