package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.shared.domain.GradeRounding;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ChangeGradeRoundingRequest(
        @NotNull GradeRounding courseworkMode,
        @NotNull GradeRounding finalMode,
        @NotNull @Min(0) @Max(2) Integer finalDecimals) {
}
