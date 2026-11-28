package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardListFilter;
import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;

import java.util.List;

public interface ListExamBoardsUseCase {
    List<ExamBoardResponse> list(ExamBoardListFilter filter);
}
