package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.evaluation.entity.GradeItemType;

public record GradePublicationSlotQuery(SectionKind sectionKind, Long sectionId, GradeItemType gradeType, Integer sequenceNumber) {
}
