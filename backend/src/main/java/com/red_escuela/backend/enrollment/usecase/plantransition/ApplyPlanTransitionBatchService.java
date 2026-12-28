package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.enrollment.dto.PlanTransitionApplyResponse;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionApplier;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ApplyPlanTransitionBatchService implements ApplyPlanTransitionBatchUseCase {

    private final PlanTransitionApplier applier;

    public ApplyPlanTransitionBatchService(PlanTransitionApplier applier) {
        this.applier = applier;
    }

    @Override
    public PlanTransitionApplyResponse applyPlanTransitionBatch(Long batchId) {
        return applier.applyBatch(batchId);
    }
}
