package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.enrollment.dto.PlanTransitionBatchResponse;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionBatchReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetPlanTransitionBatchService implements GetPlanTransitionBatchUseCase {

    private final PlanTransitionBatchReader batchReader;

    public GetPlanTransitionBatchService(PlanTransitionBatchReader batchReader) {
        this.batchReader = batchReader;
    }

    @Override
    public PlanTransitionBatchResponse getPlanTransitionBatch(Long batchId) {
        return batchReader.get(batchId);
    }
}
