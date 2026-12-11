package com.red_escuela.backend.billing.simulation.dto;

import com.red_escuela.backend.billing.simulation.service.FeeSimulationService.FeeSimulation;

import java.time.YearMonth;
import java.util.List;

public record FeeSimulationResponse(YearMonth period, List<SimulatedChargeResponse> charges, List<String> planningDecisionCodes) {

    public static FeeSimulationResponse of(YearMonth period, FeeSimulation simulation) {
        return new FeeSimulationResponse(period, simulation.charges().stream().map(SimulatedChargeResponse::of).toList(), simulation.planningDecisionCodes());
    }
}
