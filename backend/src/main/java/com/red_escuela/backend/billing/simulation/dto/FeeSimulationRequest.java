package com.red_escuela.backend.billing.simulation.dto;

import com.red_escuela.backend.billing.simulation.domain.SimulatedEnrollmentType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.YearMonth;

public record FeeSimulationRequest(@NotNull SimulatedEnrollmentType enrollmentType, @NotNull Long enrollmentId, @NotNull YearMonth period, @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate paymentDate) {
}
