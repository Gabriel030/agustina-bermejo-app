package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.IntermediateTitleResponse;
import com.red_escuela.backend.academicstructure.dto.SaveIntermediateTitleRequest;
import com.red_escuela.backend.academicstructure.usecase.curriculumplan.CreateIntermediateTitleUseCase;
import com.red_escuela.backend.academicstructure.usecase.curriculumplan.DeactivateIntermediateTitleUseCase;
import com.red_escuela.backend.academicstructure.usecase.curriculumplan.ListIntermediateTitlesUseCase;
import com.red_escuela.backend.academicstructure.usecase.curriculumplan.UpdateIntermediateTitleUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class CurriculumPlanIntermediateTitleController {

    private final ListIntermediateTitlesUseCase listIntermediateTitlesUseCase;
    private final CreateIntermediateTitleUseCase createIntermediateTitleUseCase;
    private final UpdateIntermediateTitleUseCase updateIntermediateTitleUseCase;
    private final DeactivateIntermediateTitleUseCase deactivateIntermediateTitleUseCase;

    public CurriculumPlanIntermediateTitleController(ListIntermediateTitlesUseCase listIntermediateTitlesUseCase,
                                                     CreateIntermediateTitleUseCase createIntermediateTitleUseCase,
                                                     UpdateIntermediateTitleUseCase updateIntermediateTitleUseCase,
                                                     DeactivateIntermediateTitleUseCase deactivateIntermediateTitleUseCase) {
        this.listIntermediateTitlesUseCase = listIntermediateTitlesUseCase;
        this.createIntermediateTitleUseCase = createIntermediateTitleUseCase;
        this.updateIntermediateTitleUseCase = updateIntermediateTitleUseCase;
        this.deactivateIntermediateTitleUseCase = deactivateIntermediateTitleUseCase;
    }

    @GetMapping("/curriculum-plans/{planId}/intermediate-titles")
    @RequiresPermission(code = "academicstructure.manage_intermediate_titles")
    public List<IntermediateTitleResponse> list(@PathVariable Long planId) {
        return listIntermediateTitlesUseCase.listIntermediateTitles(planId);
    }

    @PostMapping("/curriculum-plans/{planId}/intermediate-titles")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "academicstructure.manage_intermediate_titles")
    public IntermediateTitleResponse create(@PathVariable Long planId,
                                            @Valid @RequestBody SaveIntermediateTitleRequest request) {
        return createIntermediateTitleUseCase.createIntermediateTitle(planId, request);
    }

    @PutMapping("/curriculum-plans/{planId}/intermediate-titles/{titleId}")
    @RequiresPermission(code = "academicstructure.manage_intermediate_titles")
    public IntermediateTitleResponse update(@PathVariable Long planId, @PathVariable Long titleId,
                                            @Valid @RequestBody SaveIntermediateTitleRequest request) {
        return updateIntermediateTitleUseCase.updateIntermediateTitle(planId, titleId, request);
    }

    @DeleteMapping("/curriculum-plans/{planId}/intermediate-titles/{titleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.manage_intermediate_titles")
    public void deactivate(@PathVariable Long planId, @PathVariable Long titleId) {
        deactivateIntermediateTitleUseCase.deactivateIntermediateTitle(planId, titleId);
    }
}
