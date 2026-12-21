package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.planmapping.PrecheckWarning;
import com.red_escuela.backend.academicstructure.domain.planmapping.PrecheckWarningCode;

public record PrecheckWarningResponse(PrecheckWarningCode code, Long subjectId, String message) {

    public static PrecheckWarningResponse from(PrecheckWarning warning) {
        return new PrecheckWarningResponse(warning.code(), warning.subjectId(), warning.message());
    }
}
