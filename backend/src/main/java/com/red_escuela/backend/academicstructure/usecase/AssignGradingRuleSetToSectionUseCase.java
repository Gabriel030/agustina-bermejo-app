package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.GradingRuleSetAssignmentResponse;

public interface AssignGradingRuleSetToSectionUseCase {
    GradingRuleSetAssignmentResponse execute(AssignGradingRuleSetToSectionCommand command);
}
