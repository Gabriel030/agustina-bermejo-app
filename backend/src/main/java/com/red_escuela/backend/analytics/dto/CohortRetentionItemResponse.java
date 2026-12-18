package com.red_escuela.backend.analytics.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.red_escuela.backend.shared.domain.Percentage;
import io.swagger.v3.oas.annotations.media.Schema;

public record CohortRetentionItemResponse(long cohortId, String cohortCode, long programId, String programName, long enrolled,
                                          long active, long graduated, long droppedOut, long otherWithdrawn,
                                          @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @JsonInclude(JsonInclude.Include.NON_NULL) Percentage retentionPercent,
                                          @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Promedio de meses entre el alta y el egreso de quienes egresaron; se omite si nadie egresó")
                                          @JsonInclude(JsonInclude.Include.NON_NULL) Double averageMonthsToGraduation,
                                          @Schema(description = "La cohorte incluye inscripciones de alumnos importados del legajo anterior") boolean includesImportedData,
                                          @Schema(description = "La cohorte tiene menos inscripciones que el mínimo para mostrar tasas confiables") boolean insufficientData) {
}
