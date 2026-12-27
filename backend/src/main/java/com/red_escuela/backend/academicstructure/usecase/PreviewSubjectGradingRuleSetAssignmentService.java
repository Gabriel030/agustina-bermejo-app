package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.AssignGradingRuleSetToSubjectsRequest;
import com.red_escuela.backend.academicstructure.dto.SubjectGradingRuleSetAssignmentItem;
import com.red_escuela.backend.academicstructure.dto.SubjectGradingRuleSetAssignmentResponse;
import com.red_escuela.backend.academicstructure.service.SubjectGradingRuleSetAssessor;
import com.red_escuela.backend.shared.UseCase;
import java.util.List;

@UseCase
public class PreviewSubjectGradingRuleSetAssignmentService implements PreviewSubjectGradingRuleSetAssignmentUseCase {

    private final SubjectGradingRuleSetAssessor assessor;

    public PreviewSubjectGradingRuleSetAssignmentService(SubjectGradingRuleSetAssessor assessor) {
        this.assessor = assessor;
    }

    @Override
    public SubjectGradingRuleSetAssignmentResponse execute(AssignGradingRuleSetToSubjectsRequest request) {
        Long gradingRuleSetId = request.gradingRuleSetId();
        assessor.requireAssignable(gradingRuleSetId);
        List<SubjectGradingRuleSetAssignmentItem> items = request.subjectIds().stream().distinct()
                .map(subjectId -> assessor.assess(subjectId, gradingRuleSetId))
                .toList();
        return SubjectGradingRuleSetAssignmentResponse.of(gradingRuleSetId, items);
    }
}
