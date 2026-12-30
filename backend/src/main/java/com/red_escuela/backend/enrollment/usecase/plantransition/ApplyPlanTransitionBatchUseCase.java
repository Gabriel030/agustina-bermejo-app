package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.enrollment.dto.PlanTransitionApplyResponse;

public interface ApplyPlanTransitionBatchUseCase {

    PlanTransitionApplyResponse applyPlanTransitionBatch(Long batchId);
}
