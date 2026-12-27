package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.SectionKind;

public record InstructorSectionView(SectionKind kind, Long sectionId, String sectionName, String subjectName, Long termId) {
}
