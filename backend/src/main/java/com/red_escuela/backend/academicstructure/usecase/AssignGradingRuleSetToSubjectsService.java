package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.AssignGradingRuleSetToSubjectsRequest;
import com.red_escuela.backend.academicstructure.dto.SubjectGradingRuleSetAssignmentItem;
import com.red_escuela.backend.academicstructure.dto.SubjectGradingRuleSetAssignmentResponse;
import com.red_escuela.backend.academicstructure.service.SubjectGradingRuleSetAssessor;
import com.red_escuela.backend.academicstructure.service.SubjectGradingRuleSetAssigner;
import com.red_escuela.backend.shared.UseCase;
import java.util.List;

@UseCase
public class AssignGradingRuleSetToSubjectsService implements AssignGradingRuleSetToSubjectsUseCase {

    private final SubjectGradingRuleSetAssessor assessor;
    private final SubjectGradingRuleSetAssigner assigner;

    public AssignGradingRuleSetToSubjectsService(SubjectGradingRuleSetAssessor assessor, SubjectGradingRuleSetAssigner assigner) {
        this.assessor = assessor;
        this.assigner = assigner;
    }

    @Override
    public SubjectGradingRuleSetAssignmentResponse execute(AssignGradingRuleSetToSubjectsRequest request) {
        Long gradingRuleSetId = request.gradingRuleSetId();
        assessor.requireAssignable(gradingRuleSetId);
        List<SubjectGradingRuleSetAssignmentItem> items = request.subjectIds().stream().distinct()
                .map(subjectId -> assigner.assignToSubject(subjectId, gradingRuleSetId))
                .toList();
        return SubjectGradingRuleSetAssignmentResponse.of(gradingRuleSetId, items);
    }
}
