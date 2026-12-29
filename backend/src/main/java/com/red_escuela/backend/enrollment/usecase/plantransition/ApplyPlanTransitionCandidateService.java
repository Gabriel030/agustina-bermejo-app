package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.enrollment.dto.PlanTransitionApplyResponse;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionApplier;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ApplyPlanTransitionCandidateService implements ApplyPlanTransitionCandidateUseCase {

    private final PlanTransitionApplier applier;

    public ApplyPlanTransitionCandidateService(PlanTransitionApplier applier) {
        this.applier = applier;
    }

    @Override
    public PlanTransitionApplyResponse applyPlanTransitionCandidate(Long batchId, Long candidateId) {
        return applier.applyCandidate(batchId, candidateId);
    }
}
