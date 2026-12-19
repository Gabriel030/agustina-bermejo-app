package com.red_escuela.backend.analytics.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record CombinedRiskResponse(List<CombinedRiskItemResponse> items, long total, int page, int size,
                                   @Schema(description = "Falso cuando la facturación está apagada o en espejo: la señal OVERDUE_DEBT no se evalúa ni se cuenta") boolean overdueSignalEvaluated,
                                   @Schema(description = "Alguno de los alumnos del período fue importado del legajo anterior") boolean includesImportedData,
                                   @Schema(description = "Hay menos alumnos cursando en el período que el mínimo para sacar conclusiones confiables") boolean insufficientData) {
}
