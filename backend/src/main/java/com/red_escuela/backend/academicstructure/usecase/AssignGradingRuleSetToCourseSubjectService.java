package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.GradingRuleSetAssignmentResponse;
import com.red_escuela.backend.academicstructure.service.CourseSubjectGradingRuleSetAssigner;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class AssignGradingRuleSetToCourseSubjectService implements AssignGradingRuleSetToCourseSubjectUseCase {

    private final CourseSubjectGradingRuleSetAssigner assigner;

    public AssignGradingRuleSetToCourseSubjectService(CourseSubjectGradingRuleSetAssigner assigner) {
        this.assigner = assigner;
    }

    @Override
    public GradingRuleSetAssignmentResponse execute(AssignGradingRuleSetToCourseSubjectCommand command) {
        return assigner.assignToCourseSubject(command.courseSubjectId(), command.gradingRuleSetId());
    }
}
