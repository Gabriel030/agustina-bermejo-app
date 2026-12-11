package com.red_escuela.backend.billing.simulation.usecase;

import com.red_escuela.backend.billing.simulation.dto.FeeSimulationRequest;
import com.red_escuela.backend.billing.simulation.dto.FeeSimulationResponse;

public interface SimulateFeeUseCase {
    FeeSimulationResponse simulate(FeeSimulationRequest request);
}
