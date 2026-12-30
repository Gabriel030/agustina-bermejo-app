package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.enrollment.dto.PlanTransitionBatchResponse;

public interface ReturnPlanTransitionBatchUseCase {

    PlanTransitionBatchResponse returnPlanTransitionBatch(Long batchId, String notes);
}
