package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationResponse;

public interface CreateManualExamBoardRegistrationUseCase {
    ExamBoardRegistrationResponse create(CreateManualExamBoardRegistrationCommand command);
}
