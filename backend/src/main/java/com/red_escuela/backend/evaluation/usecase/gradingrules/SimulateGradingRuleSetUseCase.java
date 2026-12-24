package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.dto.GradingRuleSimulationResponse;
import com.red_escuela.backend.evaluation.dto.SimulateGradingRuleSetRequest;

public interface SimulateGradingRuleSetUseCase {
    GradingRuleSimulationResponse simulateGradingRuleSet(SimulateGradingRuleSetRequest request);
}
