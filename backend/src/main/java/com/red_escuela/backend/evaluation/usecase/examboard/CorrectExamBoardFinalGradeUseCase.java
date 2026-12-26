package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardGradeChangeResponse;

public interface CorrectExamBoardFinalGradeUseCase {
    ExamBoardGradeChangeResponse correct(CorrectExamBoardFinalGradeCommand command);
}
