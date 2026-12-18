package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.academicstructure.domain.SectionKind;

public record GradePublicationInboxFilter(Long termId, SectionKind sectionKind, Long submittedById, String query) {
}
