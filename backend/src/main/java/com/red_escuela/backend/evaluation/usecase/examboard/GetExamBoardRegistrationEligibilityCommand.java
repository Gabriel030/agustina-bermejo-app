package com.red_escuela.backend.evaluation.usecase.examboard;

public record GetExamBoardRegistrationEligibilityCommand(Long studentId, Long examBoardId, Long programSectionEnrollmentId) {
}
