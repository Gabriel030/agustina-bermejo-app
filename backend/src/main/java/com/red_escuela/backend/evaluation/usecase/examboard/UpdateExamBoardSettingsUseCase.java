package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardSettingsResponse;
import com.red_escuela.backend.evaluation.dto.UpdateExamBoardSettingsRequest;

public interface UpdateExamBoardSettingsUseCase {
    ExamBoardSettingsResponse update(UpdateExamBoardSettingsRequest request);
}
