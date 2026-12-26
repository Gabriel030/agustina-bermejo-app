package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.PlanCorrectionConfirmResponse;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionHistoryEntryResponse;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionPreviewResponse;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionRequest;
import com.red_escuela.backend.academicstructure.usecase.plancorrection.ConfirmPlanCorrectionUseCase;
import com.red_escuela.backend.academicstructure.usecase.plancorrection.ListPlanCorrectionsUseCase;
import com.red_escuela.backend.academicstructure.usecase.plancorrection.PreviewPlanCorrectionUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class PlanCorrectionController {

    private final PreviewPlanCorrectionUseCase previewPlanCorrectionUseCase;
    private final ConfirmPlanCorrectionUseCase confirmPlanCorrectionUseCase;
    private final ListPlanCorrectionsUseCase listPlanCorrectionsUseCase;

    public PlanCorrectionController(PreviewPlanCorrectionUseCase previewPlanCorrectionUseCase,
            ConfirmPlanCorrectionUseCase confirmPlanCorrectionUseCase,
            ListPlanCorrectionsUseCase listPlanCorrectionsUseCase) {
        this.previewPlanCorrectionUseCase = previewPlanCorrectionUseCase;
        this.confirmPlanCorrectionUseCase = confirmPlanCorrectionUseCase;
        this.listPlanCorrectionsUseCase = listPlanCorrectionsUseCase;
    }

    @PostMapping("/curriculum-plans/{id}/corrections/preview")
    @RequiresPermission(code = "academicstructure.correct_locked_plan")
    public PlanCorrectionPreviewResponse preview(@PathVariable Long id, @Valid @RequestBody PlanCorrectionRequest request) {
        return previewPlanCorrectionUseCase.previewPlanCorrection(id, request);
    }

    @PostMapping("/curriculum-plans/{id}/corrections")
    @RequiresPermission(code = "academicstructure.correct_locked_plan")
    public PlanCorrectionConfirmResponse confirm(@PathVariable Long id, @Valid @RequestBody PlanCorrectionRequest request) {
        return confirmPlanCorrectionUseCase.confirmPlanCorrection(id, request);
    }

    @GetMapping("/curriculum-plans/{id}/corrections")
    @RequiresPermission(code = "academicstructure.manage_programs")
    public List<PlanCorrectionHistoryEntryResponse> list(@PathVariable Long id) {
        return listPlanCorrectionsUseCase.listPlanCorrections(id);
    }
}
