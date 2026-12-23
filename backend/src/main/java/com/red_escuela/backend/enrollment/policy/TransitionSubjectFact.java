package com.red_escuela.backend.enrollment.policy;

public record TransitionSubjectFact(Long subjectId, TransitionCourseStatus status, boolean openExamBoard) {
}
