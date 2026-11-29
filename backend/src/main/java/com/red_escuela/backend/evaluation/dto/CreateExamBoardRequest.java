package com.red_escuela.backend.evaluation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.List;

public record CreateExamBoardRequest(
        Long subjectId, Long courseSubjectId, @NotNull Long termId,
        @NotNull LocalDateTime examDate, LocalDateTime registrationStart, LocalDateTime registrationEnd,
        String classroom,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) List<@NotNull Long> tribunalInstructorIds) {

    public CreateExamBoardRequest(
            Long subjectId, Long courseSubjectId, Long termId,
            LocalDateTime examDate, LocalDateTime registrationStart, LocalDateTime registrationEnd,
            String classroom) {
        this(subjectId, courseSubjectId, termId, examDate, registrationStart, registrationEnd, classroom, null);
    }

    public List<Long> tribunalInstructorIdsOrEmpty() {
        return tribunalInstructorIds == null ? List.of() : tribunalInstructorIds;
    }
}
