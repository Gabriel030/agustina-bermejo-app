package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.enrollment.dto.PlanTransitionCandidateSummaryResponse;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionCandidateReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListPlanTransitionCandidatesService implements ListPlanTransitionCandidatesUseCase {

    private final PlanTransitionCandidateReader candidateReader;

    public ListPlanTransitionCandidatesService(PlanTransitionCandidateReader candidateReader) {
        this.candidateReader = candidateReader;
    }

    @Override
    public PageResponse<PlanTransitionCandidateSummaryResponse> listPlanTransitionCandidates(
            ListPlanTransitionCandidatesCommand command) {
        return candidateReader.list(command.batchId(), command.cohortId(), command.entryYear(), command.category(),
                command.verdict(), command.page(), command.size());
    }
}
