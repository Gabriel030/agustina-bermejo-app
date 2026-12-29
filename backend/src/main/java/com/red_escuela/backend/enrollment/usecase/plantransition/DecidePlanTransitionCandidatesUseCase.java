package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.enrollment.dto.PlanTransitionDecisionResultResponse;
import com.red_escuela.backend.enrollment.dto.PlanTransitionDecisionRequest;

public interface DecidePlanTransitionCandidatesUseCase {

    PlanTransitionDecisionResultResponse decidePlanTransitionCandidates(Long batchId, PlanTransitionDecisionRequest request);
}
