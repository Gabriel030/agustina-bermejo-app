package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardManualRegistrationCandidateResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListExamBoardManualRegistrationCandidatesUseCase {
    PageResponse<ExamBoardManualRegistrationCandidateResponse> list(ListExamBoardManualRegistrationCandidatesCommand command);
}
