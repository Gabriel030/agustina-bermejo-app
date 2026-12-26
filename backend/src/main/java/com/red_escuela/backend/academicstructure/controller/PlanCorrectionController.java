package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.PlanCorrectionPreviewResponse;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionRequest;
import com.red_escuela.backend.academicstructure.usecase.plancorrection.PreviewPlanCorrectionUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PlanCorrectionController {

    private final PreviewPlanCorrectionUseCase previewPlanCorrectionUseCase;

    public PlanCorrectionController(PreviewPlanCorrectionUseCase previewPlanCorrectionUseCase) {
        this.previewPlanCorrectionUseCase = previewPlanCorrectionUseCase;
    }

    @PostMapping("/curriculum-plans/{id}/corrections/preview")
    @RequiresPermission(code = "academicstructure.correct_locked_plan")
    public PlanCorrectionPreviewResponse preview(@PathVariable Long id, @Valid @RequestBody PlanCorrectionRequest request) {
        return previewPlanCorrectionUseCase.previewPlanCorrection(id, request);
    }
}
