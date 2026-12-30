package com.red_escuela.backend.evaluation.usecase.examboard;

public record ListExamBoardManualRegistrationCandidatesCommand(Long examBoardId, String query, int page, int size) {
}
