package com.red_escuela.backend.analytics.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record CombinedRiskItemResponse(long studentId, String firstName, String lastName, String documentNumber,
                                       long programId, String programName,
                                       @Schema(description = "Señales activas del alumno en el período; siempre dos o más") List<CombinedRiskSignal> signals) {
}
