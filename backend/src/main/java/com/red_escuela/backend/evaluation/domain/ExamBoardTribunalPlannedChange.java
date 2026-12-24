package com.red_escuela.backend.evaluation.domain;

public record ExamBoardTribunalPlannedChange(ExamBoardTribunalChangeType type, Long instructorId, Long previousInstructorId) {
}
