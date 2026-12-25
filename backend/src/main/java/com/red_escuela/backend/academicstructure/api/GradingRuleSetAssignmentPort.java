package com.red_escuela.backend.academicstructure.api;

public interface GradingRuleSetAssignmentPort {
    void requireAssignable(Long gradingRuleSetId);

    boolean fitsEvaluationShape(Long gradingRuleSetId, int examCount, int courseworkCount);
}
