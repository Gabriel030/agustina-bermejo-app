package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardManualRegistrationCandidateResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardManualRegistrationCandidateFinder;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

import java.util.List;

@UseCase
public class ListExamBoardManualRegistrationCandidatesService implements ListExamBoardManualRegistrationCandidatesUseCase {

    private static final int MIN_QUERY_LENGTH = 2;

    private final ExamBoardManualRegistrationCandidateFinder candidateFinder;

    public ListExamBoardManualRegistrationCandidatesService(ExamBoardManualRegistrationCandidateFinder candidateFinder) {
        this.candidateFinder = candidateFinder;
    }

    @Override
    public PageResponse<ExamBoardManualRegistrationCandidateResponse> list(ListExamBoardManualRegistrationCandidatesCommand command) {
        String query = command.query() == null ? "" : command.query().trim();
        if (query.length() < MIN_QUERY_LENGTH) {
            return PageResponse.of(List.of(), command.page(), command.size());
        }
        List<ExamBoardManualRegistrationCandidateResponse> candidates = candidateFinder.find(command.examBoardId(), query);
        return PageResponse.of(candidates, command.page(), command.size());
    }
}
