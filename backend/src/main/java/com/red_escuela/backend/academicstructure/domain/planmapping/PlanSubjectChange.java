package com.red_escuela.backend.academicstructure.domain.planmapping;

public record PlanSubjectChange(PlanSubjectField field, String before, String after) {

    public String describe() {
        return field.label() + ": de " + field.describe(before) + " a " + field.describe(after);
    }
}
