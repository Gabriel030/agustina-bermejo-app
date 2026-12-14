package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

public record IntermediateTitleResponse(
        Long id,
        Long planId,
        String name,
        LocalDate validFrom,
        @Schema(nullable = true) LocalDate validTo,
        @Schema(nullable = true) Integer minCredits,
        List<IntermediateTitleSubjectResponse> subjects) {

    public record IntermediateTitleSubjectResponse(Long programSubjectId, Long subjectId, String subjectName,
                                                   Integer credits) {
    }
}
