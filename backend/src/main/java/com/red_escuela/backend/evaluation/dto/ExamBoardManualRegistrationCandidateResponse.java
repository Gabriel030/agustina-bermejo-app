package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.entity.ExamBoardEnrollmentKind;
import io.swagger.v3.oas.annotations.media.Schema;

public record ExamBoardManualRegistrationCandidateResponse(
        Long personId,
        String name,
        String lastname,
        String dni,
        ExamBoardEnrollmentKind enrollmentKind,
        @Schema(nullable = true) Long programSectionEnrollmentId,
        @Schema(nullable = true) Long courseSectionEnrollmentId,
        String programOrCourseName,
        boolean alreadyRegistered) {
}
