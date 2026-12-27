package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.AssignEvaluationSchemeToSubjectsRequest;
import com.red_escuela.backend.academicstructure.dto.SubjectEvaluationAssignmentResponse;

public interface PreviewSubjectEvaluationSchemeAssignmentUseCase {
    SubjectEvaluationAssignmentResponse execute(AssignEvaluationSchemeToSubjectsRequest request);
}
