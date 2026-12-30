package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardGradeChangeResponse;

import java.util.List;

public interface ListExamBoardGradeChangesUseCase {
    List<ExamBoardGradeChangeResponse> list(Long examBoardId);
}
