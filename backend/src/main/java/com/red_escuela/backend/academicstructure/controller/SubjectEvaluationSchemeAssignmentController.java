package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.AssignEvaluationSchemeToSubjectsRequest;
import com.red_escuela.backend.academicstructure.dto.SubjectEvaluationAssignmentResponse;
import com.red_escuela.backend.academicstructure.usecase.AssignEvaluationSchemeToSubjectsUseCase;
import com.red_escuela.backend.academicstructure.usecase.PreviewSubjectEvaluationSchemeAssignmentUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermissionWithoutInheritance;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/subjects/evaluation-scheme-assignments")
public class SubjectEvaluationSchemeAssignmentController {

    private final PreviewSubjectEvaluationSchemeAssignmentUseCase previewAssignment;
    private final AssignEvaluationSchemeToSubjectsUseCase assignEvaluationScheme;

    public SubjectEvaluationSchemeAssignmentController(PreviewSubjectEvaluationSchemeAssignmentUseCase previewAssignment,
                                                       AssignEvaluationSchemeToSubjectsUseCase assignEvaluationScheme) {
        this.previewAssignment = previewAssignment;
        this.assignEvaluationScheme = assignEvaluationScheme;
    }

    @PostMapping("/preview")
    @RequiresPermissionWithoutInheritance(code = "academicstructure.assign_subject_evaluation_scheme")
    public SubjectEvaluationAssignmentResponse preview(@Valid @RequestBody AssignEvaluationSchemeToSubjectsRequest request) {
        return previewAssignment.execute(request);
    }

    @PostMapping
    @RequiresPermissionWithoutInheritance(code = "academicstructure.assign_subject_evaluation_scheme")
    public SubjectEvaluationAssignmentResponse assign(@Valid @RequestBody AssignEvaluationSchemeToSubjectsRequest request) {
        return assignEvaluationScheme.execute(request);
    }
}
