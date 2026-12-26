package com.red_escuela.backend.academicstructure.usecase.plancorrection;

import com.red_escuela.backend.academicstructure.dto.PlanCorrectionPreviewResponse;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionRequest;
import com.red_escuela.backend.academicstructure.service.PlanCorrectionPreviewer;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class PreviewPlanCorrectionService implements PreviewPlanCorrectionUseCase {

    private final PlanCorrectionPreviewer previewer;

    public PreviewPlanCorrectionService(PlanCorrectionPreviewer previewer) {
        this.previewer = previewer;
    }

    @Override
    public PlanCorrectionPreviewResponse previewPlanCorrection(Long planId, PlanCorrectionRequest request) {
        return previewer.preview(planId, request);
    }
}
