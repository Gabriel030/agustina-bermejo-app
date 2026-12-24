package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.enrollment.dto.PlanTransitionCandidateDetailResponse;

public interface GetPlanTransitionCandidateUseCase {
    PlanTransitionCandidateDetailResponse getPlanTransitionCandidate(GetPlanTransitionCandidateCommand command);
}
