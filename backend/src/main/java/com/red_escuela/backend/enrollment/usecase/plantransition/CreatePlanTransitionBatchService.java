package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.enrollment.dto.PlanTransitionBatchResponse;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionBatchCreator;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionBatchReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreatePlanTransitionBatchService implements CreatePlanTransitionBatchUseCase {

    private final PlanTransitionBatchCreator batchCreator;
    private final PlanTransitionBatchReader batchReader;

    public CreatePlanTransitionBatchService(PlanTransitionBatchCreator batchCreator,
                                            PlanTransitionBatchReader batchReader) {
        this.batchCreator = batchCreator;
        this.batchReader = batchReader;
    }

    @Override
    public PlanTransitionBatchResponse createPlanTransitionBatch(CreatePlanTransitionBatchCommand command) {
        Long batchId = batchCreator.create(command.fromPlanId(), command.toPlanId(), command.notes());
        return batchReader.get(batchId);
    }
}
