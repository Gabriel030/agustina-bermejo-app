package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.CreateManualExamBoardRegistrationRequest;

public record CreateManualExamBoardRegistrationCommand(Long examBoardId, CreateManualExamBoardRegistrationRequest request) {
}
