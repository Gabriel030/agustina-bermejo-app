package com.red_escuela.backend.evaluation.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.red_escuela.backend.shared.domain.Grade;
import java.util.List;

public record SimulateGradingRuleSetRequest(
        @NotNull @Min(0) @Max(4) Integer examCountExpected,
        @NotNull @Min(0) @Max(20) Integer courseworkCountExpected,
        @NotNull Boolean hasFinal,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Grade minRegularGrade,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Grade minApprovalGrade,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Grade promotionMinGrade,
        @NotNull @Size(max = 4) @ArraySchema(schema = @Schema(nullable = true)) List<Grade> examGrades,
        @NotNull @Size(max = 20) @ArraySchema(schema = @Schema(nullable = true)) List<Grade> courseworkGrades,
        @NotNull Boolean overdueDebt,
        @NotNull Boolean documentsComplete,
        @NotNull Boolean requirementsPending,
        @NotNull Boolean freeByAbsences) {
}
