package com.red_escuela.backend.evaluation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

public record CreateExamBoardRequest(
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) Long subjectId, @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) Long courseSubjectId, @NotNull Long termId,
        @NotNull LocalDateTime examDate, @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) LocalDateTime registrationStart, @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) LocalDateTime registrationEnd,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) String classroom,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) List<@NotNull Long> tribunalInstructorIds,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) Long presidentInstructorId) {

    public CreateExamBoardRequest(
            Long subjectId, Long courseSubjectId, Long termId,
            LocalDateTime examDate, LocalDateTime registrationStart, LocalDateTime registrationEnd,
            String classroom) {
        this(subjectId, courseSubjectId, termId, examDate, registrationStart, registrationEnd, classroom, null, null);
    }

    public CreateExamBoardRequest(
            Long subjectId, Long courseSubjectId, Long termId,
            LocalDateTime examDate, LocalDateTime registrationStart, LocalDateTime registrationEnd,
            String classroom, List<Long> tribunalInstructorIds) {
        this(subjectId, courseSubjectId, termId, examDate, registrationStart, registrationEnd, classroom, tribunalInstructorIds, null);
    }

    public List<Long> tribunalInstructorIdsOrEmpty() {
        return tribunalInstructorIds == null ? List.of() : tribunalInstructorIds;
    }
}
