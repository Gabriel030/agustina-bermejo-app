package com.red_escuela.backend.academicstructure.usecase.plancorrection;

import com.red_escuela.backend.academicstructure.dto.PlanCorrectionConfirmResponse;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionRequest;

public interface ConfirmPlanCorrectionUseCase {
    PlanCorrectionConfirmResponse confirmPlanCorrection(Long planId, PlanCorrectionRequest request);
}
