package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.enrollment.dto.PlanTransitionBatchResponse;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionBatchReader;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionBatchSigner;

@UseCase
public class ApprovePlanTransitionBatchService implements ApprovePlanTransitionBatchUseCase {

    private final PlanTransitionBatchSigner batchSigner;
    private final PlanTransitionBatchReader batchReader;

    public ApprovePlanTransitionBatchService(PlanTransitionBatchSigner batchSigner, PlanTransitionBatchReader batchReader) {
        this.batchSigner = batchSigner;
        this.batchReader = batchReader;
    }

    @Override
    public PlanTransitionBatchResponse approvePlanTransitionBatch(Long batchId) {
        batchSigner.approve(batchId);
        return batchReader.get(batchId);
    }
}
