package com.red_escuela.backend.academicstructure.domain.planmapping;

public record PrecheckWarning(PrecheckWarningCode code, Long subjectId, String message, PlanSubjectChange change) {

    public PrecheckWarning(PrecheckWarningCode code, Long subjectId, String message) {
        this(code, subjectId, message, null);
    }
}
