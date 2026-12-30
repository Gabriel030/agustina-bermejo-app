package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.enrollment.dto.PlanTransitionBatchResponse;

public interface ApprovePlanTransitionBatchUseCase {

    PlanTransitionBatchResponse approvePlanTransitionBatch(Long batchId);
}
