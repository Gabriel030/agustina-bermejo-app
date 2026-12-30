package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.domain.SectionKind;

public record AssignGradingRuleSetToSectionCommand(SectionKind kind, Long sectionId, Long gradingRuleSetId) {
}
