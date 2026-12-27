package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.domain.EvaluationSchemeShape;
import com.red_escuela.backend.academicstructure.dto.AssignEvaluationSchemeToSubjectsRequest;
import com.red_escuela.backend.academicstructure.dto.SubjectEvaluationAssignmentItem;
import com.red_escuela.backend.academicstructure.dto.SubjectEvaluationAssignmentResponse;
import com.red_escuela.backend.academicstructure.service.SubjectEvaluationSchemeAssignmentAssessor;
import com.red_escuela.backend.shared.UseCase;
import java.util.List;

@UseCase
public class PreviewSubjectEvaluationSchemeAssignmentService implements PreviewSubjectEvaluationSchemeAssignmentUseCase {

    private final SubjectEvaluationSchemeAssignmentAssessor assessor;

    public PreviewSubjectEvaluationSchemeAssignmentService(SubjectEvaluationSchemeAssignmentAssessor assessor) {
        this.assessor = assessor;
    }

    @Override
    public SubjectEvaluationAssignmentResponse execute(AssignEvaluationSchemeToSubjectsRequest request) {
        Long evaluationSchemeId = request.evaluationSchemeId();
        EvaluationSchemeShape shape = assessor.requireSchemeShape(evaluationSchemeId);
        List<SubjectEvaluationAssignmentItem> items = request.subjectIds().stream().distinct()
                .map(subjectId -> assessor.assess(subjectId, evaluationSchemeId, shape))
                .toList();
        return SubjectEvaluationAssignmentResponse.of(evaluationSchemeId, items);
    }
}
