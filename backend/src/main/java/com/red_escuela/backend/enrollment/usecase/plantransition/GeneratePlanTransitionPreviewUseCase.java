package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.enrollment.dto.PlanTransitionBatchResponse;

public interface GeneratePlanTransitionPreviewUseCase {
    PlanTransitionBatchResponse generatePlanTransitionPreview(Long batchId);
}
