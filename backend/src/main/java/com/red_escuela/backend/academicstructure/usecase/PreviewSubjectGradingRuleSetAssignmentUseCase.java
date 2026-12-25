package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.AssignGradingRuleSetToSubjectsRequest;
import com.red_escuela.backend.academicstructure.dto.SubjectGradingRuleSetAssignmentResponse;

public interface PreviewSubjectGradingRuleSetAssignmentUseCase {
    SubjectGradingRuleSetAssignmentResponse execute(AssignGradingRuleSetToSubjectsRequest request);
}
