package com.red_escuela.backend.billing.simulation.dto;

import com.red_escuela.backend.billing.simulation.domain.SimulatedEnrollmentType;
import jakarta.validation.constraints.NotNull;

import java.time.YearMonth;

public record FeeSimulationRequest(@NotNull SimulatedEnrollmentType enrollmentType, @NotNull Long enrollmentId, @NotNull YearMonth period) {
}
