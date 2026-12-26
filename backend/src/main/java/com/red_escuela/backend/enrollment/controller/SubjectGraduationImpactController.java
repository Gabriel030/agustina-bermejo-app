package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.enrollment.dto.SubjectGraduationImpactResponse;
import com.red_escuela.backend.enrollment.usecase.curriculumprogress.PreviewSubjectGraduationImpactUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SubjectGraduationImpactController {

    private final PreviewSubjectGraduationImpactUseCase previewSubjectGraduationImpactUseCase;

    public SubjectGraduationImpactController(PreviewSubjectGraduationImpactUseCase previewSubjectGraduationImpactUseCase) {
        this.previewSubjectGraduationImpactUseCase = previewSubjectGraduationImpactUseCase;
    }

    @GetMapping("/subjects/{subjectId}/graduation-impact")
    @RequiresPermission(code = "academicstructure.manage_subjects")
    public SubjectGraduationImpactResponse previewGraduationImpact(@PathVariable Long subjectId,
            @RequestParam boolean excludedFromGraduation) {
        return previewSubjectGraduationImpactUseCase.previewSubjectGraduationImpact(subjectId, excludedFromGraduation);
    }
}
