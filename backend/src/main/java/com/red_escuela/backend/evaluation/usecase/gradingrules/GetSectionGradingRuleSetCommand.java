package com.red_escuela.backend.evaluation.usecase.gradingrules;

import com.red_escuela.backend.evaluation.domain.ClosureSectionKind;

public record GetSectionGradingRuleSetCommand(ClosureSectionKind kind, Long sectionId) {
}
