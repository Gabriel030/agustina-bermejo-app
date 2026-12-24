package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.policy.TransitionCourseStatus;

public record PlanTransitionSubjectFactResponse(Long subjectId, String subjectName, TransitionCourseStatus status,
                                                boolean openExamBoard) {
}
