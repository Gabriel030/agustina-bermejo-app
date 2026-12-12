package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record GradePublicationSlotRequest(
        @NotNull SectionKind sectionKind,
        @NotNull Long sectionId,
        @NotNull GradeItemType gradeType,
        @NotNull @Min(1) Integer sequenceNumber) {
}
