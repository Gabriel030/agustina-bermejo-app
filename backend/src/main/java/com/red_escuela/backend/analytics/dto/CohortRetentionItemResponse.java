package com.red_escuela.backend.analytics.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.red_escuela.backend.shared.domain.Percentage;
import io.swagger.v3.oas.annotations.media.Schema;

public record CohortRetentionItemResponse(long cohortId, String cohortCode, long programId, String programName, long enrolled,
                                          long active, long graduated, long droppedOut, @Schema(description = "En desuso: siempre 0, toda baja registrada cuenta como deserción en droppedOut", deprecated = true) long otherWithdrawn,
                                          @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) @JsonInclude(JsonInclude.Include.NON_NULL) Percentage retentionPercent,
                                          @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Promedio de meses entre el alta y el egreso de quienes egresaron; se omite si nadie egresó")
                                          @JsonInclude(JsonInclude.Include.NON_NULL) Double averageMonthsToGraduation,
                                          @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Mediana de meses entre el alta y el egreso de quienes egresaron; se omite si nadie egresó") @JsonInclude(JsonInclude.Include.NON_NULL) Double medianMonthsToGraduation,
                                          @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Percentil 25 de meses entre el alta y el egreso; se omite si nadie egresó") @JsonInclude(JsonInclude.Include.NON_NULL) Double p25MonthsToGraduation,
                                          @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Percentil 75 de meses entre el alta y el egreso; se omite si nadie egresó") @JsonInclude(JsonInclude.Include.NON_NULL) Double p75MonthsToGraduation,
                                          @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Duración teórica en años del plan de la cohorte; se omite si el plan no la define") @JsonInclude(JsonInclude.Include.NON_NULL) Integer plannedYears,
                                          @Schema(description = "Inscriptos que cursaron al menos una comisión (los egresados cuentan); segundo escalón del embudo") long startedCoursework,
                                          @Schema(description = "Inscriptos con al menos la mitad de las materias obligatorias del plan aprobadas (los egresados cuentan); tercer escalón del embudo") long reachedHalfway,
                                          @Schema(description = "La cohorte incluye inscripciones de alumnos importados del legajo anterior") boolean includesImportedData,
                                          @Schema(description = "La cohorte tiene menos inscripciones que el mínimo para mostrar tasas confiables") boolean insufficientData) {
}
