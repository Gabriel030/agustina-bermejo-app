package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.CreateExamBoardRequest;
import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;

public interface CreateExamBoardUseCase {
    ExamBoardResponse create(CreateExamBoardRequest request);
}
