package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationEligibilityResponse;

public interface GetExamBoardRegistrationEligibilityUseCase {
    ExamBoardRegistrationEligibilityResponse get(GetExamBoardRegistrationEligibilityCommand command);
}
