package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.planmapping.PrecheckWarning;
import com.red_escuela.backend.academicstructure.domain.planmapping.PrecheckWarningCode;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Optional;

public record PrecheckWarningResponse(PrecheckWarningCode code, Long subjectId, String message,
                                      @Schema(nullable = true) PlanSubjectChangeResponse change) {

    public static PrecheckWarningResponse from(PrecheckWarning warning) {
        PlanSubjectChangeResponse change = Optional.ofNullable(warning.change()).map(PlanSubjectChangeResponse::from).orElse(null);
        return new PrecheckWarningResponse(warning.code(), warning.subjectId(), warning.message(), change);
    }
}
