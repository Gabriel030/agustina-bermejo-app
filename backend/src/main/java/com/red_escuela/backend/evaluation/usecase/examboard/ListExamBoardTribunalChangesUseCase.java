package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardTribunalChangeResponse;

import java.util.List;

public interface ListExamBoardTribunalChangesUseCase {
    List<ExamBoardTribunalChangeResponse> list(Long examBoardId);
}
