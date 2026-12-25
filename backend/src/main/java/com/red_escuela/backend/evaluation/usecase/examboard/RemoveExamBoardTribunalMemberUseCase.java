package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;

public interface RemoveExamBoardTribunalMemberUseCase {
    ExamBoardResponse remove(RemoveExamBoardTribunalMemberCommand command);
}
