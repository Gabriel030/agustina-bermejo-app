package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.enrollment.dto.PlanTransitionBatchResponse;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionBatchReader;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionBatchSigner;

@UseCase
public class ReturnPlanTransitionBatchService implements ReturnPlanTransitionBatchUseCase {

    private final PlanTransitionBatchSigner batchSigner;
    private final PlanTransitionBatchReader batchReader;

    public ReturnPlanTransitionBatchService(PlanTransitionBatchSigner batchSigner, PlanTransitionBatchReader batchReader) {
        this.batchSigner = batchSigner;
        this.batchReader = batchReader;
    }

    @Override
    public PlanTransitionBatchResponse returnPlanTransitionBatch(Long batchId, String notes) {
        batchSigner.returnWithObservations(batchId, notes);
        return batchReader.get(batchId);
    }
}
