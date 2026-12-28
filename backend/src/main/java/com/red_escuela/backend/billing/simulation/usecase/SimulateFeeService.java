package com.red_escuela.backend.billing.simulation.usecase;

import com.red_escuela.backend.billing.simulation.domain.HypotheticalPayment;
import com.red_escuela.backend.billing.simulation.dto.FeeSimulationRequest;
import com.red_escuela.backend.billing.simulation.dto.FeeSimulationResponse;
import com.red_escuela.backend.billing.simulation.service.FeeSimulationService;
import com.red_escuela.backend.billing.simulation.service.FeeSimulationService.FeeSimulation;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class SimulateFeeService implements SimulateFeeUseCase {
    private final FeeSimulationService simulationService;

    public SimulateFeeService(FeeSimulationService simulationService) {
        this.simulationService = simulationService;
    }

    @Override
    public FeeSimulationResponse simulate(FeeSimulationRequest request) {
        HypotheticalPayment payment = paymentOf(request);
        FeeSimulation simulation = switch (request.enrollmentType()) {
            case PROGRAM -> simulationService.simulateProgramEnrollmentMonth(request.enrollmentId(), request.period(), payment);
            case COURSE -> simulationService.simulateCourseEnrollmentMonth(request.enrollmentId(), request.period(), payment);
        };
        return FeeSimulationResponse.of(request.period(), simulation);
    }

    private static HypotheticalPayment paymentOf(FeeSimulationRequest request) {
        if (request.paymentDate() == null) {
            return HypotheticalPayment.none();
        }
        return HypotheticalPayment.on(request.paymentDate());
    }
}
