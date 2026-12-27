package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.domain.EvaluationSchemeShape;
import com.red_escuela.backend.academicstructure.dto.AssignEvaluationSchemeToSubjectsRequest;
import com.red_escuela.backend.academicstructure.dto.SubjectEvaluationAssignmentItem;
import com.red_escuela.backend.academicstructure.dto.SubjectEvaluationAssignmentResponse;
import com.red_escuela.backend.academicstructure.service.SubjectEvaluationSchemeAssigner;
import com.red_escuela.backend.shared.UseCase;
import java.util.List;

@UseCase
public class AssignEvaluationSchemeToSubjectsService implements AssignEvaluationSchemeToSubjectsUseCase {

    private final SubjectEvaluationSchemeAssigner assigner;

    public AssignEvaluationSchemeToSubjectsService(SubjectEvaluationSchemeAssigner assigner) {
        this.assigner = assigner;
    }

    @Override
    public SubjectEvaluationAssignmentResponse execute(AssignEvaluationSchemeToSubjectsRequest request) {
        Long evaluationSchemeId = request.evaluationSchemeId();
        EvaluationSchemeShape shape = assigner.requireSchemeShape(evaluationSchemeId);
        List<SubjectEvaluationAssignmentItem> items = request.subjectIds().stream().distinct()
                .map(subjectId -> assigner.assignToSubject(subjectId, evaluationSchemeId, shape))
                .toList();
        return SubjectEvaluationAssignmentResponse.of(evaluationSchemeId, items);
    }
}
