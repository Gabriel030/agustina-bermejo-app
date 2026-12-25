package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.domain.GradeRoundingInForce;
import com.red_escuela.backend.evaluation.domain.GradeRoundingSource;
import com.red_escuela.backend.shared.domain.GradeRounding;
import io.swagger.v3.oas.annotations.media.Schema;

public record GradeRoundingInForceResponse(
        int year,
        GradeRoundingSource source,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer effectiveFromYear,
        GradeRounding courseworkMode,
        GradeRounding finalMode,
        int finalDecimals) {

    public static GradeRoundingInForceResponse of(int year, GradeRoundingInForce inForce) {
        return new GradeRoundingInForceResponse(year, inForce.source(), inForce.effectiveFromYear(),
                inForce.rule().courseworkMode(), inForce.rule().finalMode(), inForce.rule().finalDecimals());
    }
}
