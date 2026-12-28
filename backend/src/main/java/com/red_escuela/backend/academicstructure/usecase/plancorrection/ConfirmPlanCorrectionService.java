package com.red_escuela.backend.academicstructure.usecase.plancorrection;

import com.red_escuela.backend.academicstructure.dto.PlanCorrectionConfirmResponse;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionRequest;
import com.red_escuela.backend.academicstructure.service.PlanCorrectionConfirmer;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ConfirmPlanCorrectionService implements ConfirmPlanCorrectionUseCase {

    private final PlanCorrectionConfirmer confirmer;

    public ConfirmPlanCorrectionService(PlanCorrectionConfirmer confirmer) {
        this.confirmer = confirmer;
    }

    @Override
    public PlanCorrectionConfirmResponse confirmPlanCorrection(Long planId, PlanCorrectionRequest request) {
        return confirmer.confirm(planId, request);
    }
}
