package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.dto.GradingRuleSimulationResponse;
import com.red_escuela.backend.evaluation.dto.SimulateGradingRuleSetRequest;
import com.red_escuela.backend.evaluation.specialist.GradingRuleSimulator;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class SimulateGradingRuleSetService implements SimulateGradingRuleSetUseCase {

    private final GradingRuleSimulator simulator;

    public SimulateGradingRuleSetService(GradingRuleSimulator simulator) {
        this.simulator = simulator;
    }

    @Override
    public GradingRuleSimulationResponse simulateGradingRuleSet(SimulateGradingRuleSetRequest request) {
        return simulator.simulate(request);
    }
}
