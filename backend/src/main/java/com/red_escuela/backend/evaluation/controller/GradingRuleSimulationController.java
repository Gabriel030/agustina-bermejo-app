package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.evaluation.dto.GradingRuleSimulationResponse;
import com.red_escuela.backend.evaluation.dto.SimulateGradingRuleSetRequest;
import com.red_escuela.backend.evaluation.usecase.gradingrules.SimulateGradingRuleSetUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GradingRuleSimulationController {

    private final SimulateGradingRuleSetUseCase useCase;

    public GradingRuleSimulationController(SimulateGradingRuleSetUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/grading-rule-sets/simulations")
    @RequiresPermission(code = "evaluation.read_evaluation_settings")
    public GradingRuleSimulationResponse simulate(@Valid @RequestBody SimulateGradingRuleSetRequest request) {
        return useCase.simulateGradingRuleSet(request);
    }
}
