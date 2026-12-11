package com.red_escuela.backend.billing.simulation.controller;

import com.red_escuela.backend.billing.simulation.dto.FeeSimulationRequest;
import com.red_escuela.backend.billing.simulation.dto.FeeSimulationResponse;
import com.red_escuela.backend.billing.simulation.usecase.SimulateFeeUseCase;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiresModule(RequiresModule.BILLING)
public class FeeSimulationController {
    private final SimulateFeeUseCase simulateFeeUseCase;

    public FeeSimulationController(SimulateFeeUseCase simulateFeeUseCase) {
        this.simulateFeeUseCase = simulateFeeUseCase;
    }

    @PostMapping("/fee-simulations")
    @RequiresPermission(code = "billing.read_student_billing")
    public FeeSimulationResponse simulateFee(@Valid @RequestBody FeeSimulationRequest request) {
        return simulateFeeUseCase.simulate(request);
    }
}
