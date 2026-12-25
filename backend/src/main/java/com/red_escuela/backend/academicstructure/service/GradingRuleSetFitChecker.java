package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.GradingRuleSetAssignmentPort;
import com.red_escuela.backend.academicstructure.api.SectionEvaluationFitPort;
import com.red_escuela.backend.academicstructure.domain.EvaluationSchemeShape;
import com.red_escuela.backend.academicstructure.exception.GradingRuleSetIncompatibleWithSchemeException;
import org.springframework.stereotype.Component;

@Component
public class GradingRuleSetFitChecker {

    private final GradingRuleSetAssignmentPort gradingRuleSetPort;
    private final SectionEvaluationFitPort evaluationFitPort;

    public GradingRuleSetFitChecker(GradingRuleSetAssignmentPort gradingRuleSetPort, SectionEvaluationFitPort evaluationFitPort) {
        this.gradingRuleSetPort = gradingRuleSetPort;
        this.evaluationFitPort = evaluationFitPort;
    }

    public void requireAssignableAndFitting(Long evaluationSchemeId, Long gradingRuleSetId) {
        gradingRuleSetPort.requireAssignable(gradingRuleSetId);
        if (evaluationSchemeId == null) {
            return;
        }
        EvaluationSchemeShape shape = evaluationFitPort.requireEvaluationSchemeShape(evaluationSchemeId);
        if (!gradingRuleSetPort.fitsEvaluationShape(gradingRuleSetId, shape.examCount(), shape.courseworkCount())) {
            throw GradingRuleSetIncompatibleWithSchemeException.of(gradingRuleSetId);
        }
    }
}
