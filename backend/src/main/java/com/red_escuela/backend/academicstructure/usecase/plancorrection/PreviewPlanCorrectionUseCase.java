package com.red_escuela.backend.academicstructure.usecase.plancorrection;

import com.red_escuela.backend.academicstructure.dto.PlanCorrectionPreviewResponse;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionRequest;

public interface PreviewPlanCorrectionUseCase {
    PlanCorrectionPreviewResponse previewPlanCorrection(Long planId, PlanCorrectionRequest request);
}
