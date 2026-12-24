package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.enrollment.dto.PlanTransitionCandidateDetailResponse;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionCandidateReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetPlanTransitionCandidateService implements GetPlanTransitionCandidateUseCase {

    private final PlanTransitionCandidateReader candidateReader;

    public GetPlanTransitionCandidateService(PlanTransitionCandidateReader candidateReader) {
        this.candidateReader = candidateReader;
    }

    @Override
    public PlanTransitionCandidateDetailResponse getPlanTransitionCandidate(GetPlanTransitionCandidateCommand command) {
        return candidateReader.get(command.batchId(), command.candidateId());
    }
}
