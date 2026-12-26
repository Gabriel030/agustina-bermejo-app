package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.GradingRuleSetAssignmentResponse;

public interface AssignGradingRuleSetToCourseSubjectUseCase {
    GradingRuleSetAssignmentResponse execute(AssignGradingRuleSetToCourseSubjectCommand command);
}
