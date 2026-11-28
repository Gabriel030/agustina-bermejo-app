package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationSummaryResponse;

import java.util.List;

public interface ListExamBoardRegistrantsUseCase {
    List<ExamBoardRegistrationSummaryResponse> list(Long examBoardId);
}
