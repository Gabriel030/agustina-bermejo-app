package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.enrollment.dto.PlanTransitionDecisionResultResponse;
import com.red_escuela.backend.enrollment.dto.PlanTransitionDecisionRequest;
import com.red_escuela.backend.enrollment.dto.PlanTransitionBatchResponse;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionBatchReader;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionDecisionRecorder;

@UseCase
public class DecidePlanTransitionCandidatesService implements DecidePlanTransitionCandidatesUseCase {

    private final PlanTransitionDecisionRecorder decisionRecorder;
    private final PlanTransitionBatchReader batchReader;

    public DecidePlanTransitionCandidatesService(PlanTransitionDecisionRecorder decisionRecorder, PlanTransitionBatchReader batchReader) {
        this.decisionRecorder = decisionRecorder;
        this.batchReader = batchReader;
    }

    @Override
    public PlanTransitionDecisionResultResponse decidePlanTransitionCandidates(Long batchId, PlanTransitionDecisionRequest request) {
        PlanTransitionDecisionRecorder.Outcome outcome = decisionRecorder.record(batchId, request);
        return new PlanTransitionDecisionResultResponse(outcome.updatedCount(), outcome.skippedBlockedCount(),
                batchReader.get(batchId));
    }
}
