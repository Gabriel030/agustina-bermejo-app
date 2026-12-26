package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.enrollment.dto.PlanTransitionCandidateSummaryResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListPlanTransitionCandidatesUseCase {
    PageResponse<PlanTransitionCandidateSummaryResponse> listPlanTransitionCandidates(
            ListPlanTransitionCandidatesCommand command);
}
