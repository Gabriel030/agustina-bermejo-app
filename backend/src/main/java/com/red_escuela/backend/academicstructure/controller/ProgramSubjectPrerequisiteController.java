package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.AddPrerequisitesInBulkRequest;
import com.red_escuela.backend.academicstructure.dto.BulkPrerequisiteResponse;
import com.red_escuela.backend.academicstructure.dto.PrerequisiteHistoryEntryResponse;
import com.red_escuela.backend.academicstructure.dto.PrerequisiteResponse;
import com.red_escuela.backend.academicstructure.dto.PrerequisiteRemovalPreviewResponse;
import com.red_escuela.backend.academicstructure.dto.UpdatePrerequisiteRequirementsRequest;
import com.red_escuela.backend.academicstructure.usecase.prerequisite.AddPrerequisitesInBulkCommand;
import com.red_escuela.backend.academicstructure.usecase.prerequisite.AddPrerequisitesInBulkUseCase;
import com.red_escuela.backend.academicstructure.usecase.prerequisite.ListPlanPrerequisiteHistoryUseCase;
import com.red_escuela.backend.academicstructure.usecase.prerequisite.ListPrerequisiteHistoryCommand;
import com.red_escuela.backend.academicstructure.usecase.prerequisite.ListProgramSubjectPrerequisiteHistoryUseCase;
import com.red_escuela.backend.academicstructure.usecase.prerequisite.PreviewPrerequisiteRemovalUseCase;
import com.red_escuela.backend.academicstructure.usecase.prerequisite.UpdatePrerequisiteRequirementsCommand;
import com.red_escuela.backend.academicstructure.usecase.prerequisite.UpdatePrerequisiteRequirementsUseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ProgramSubjectPrerequisiteController {

    private final AddPrerequisitesInBulkUseCase addPrerequisitesInBulkUseCase;
    private final PreviewPrerequisiteRemovalUseCase previewPrerequisiteRemovalUseCase;
    private final UpdatePrerequisiteRequirementsUseCase updatePrerequisiteRequirementsUseCase;
    private final ListPlanPrerequisiteHistoryUseCase listPlanPrerequisiteHistoryUseCase;
    private final ListProgramSubjectPrerequisiteHistoryUseCase listProgramSubjectPrerequisiteHistoryUseCase;

    public ProgramSubjectPrerequisiteController(
            AddPrerequisitesInBulkUseCase addPrerequisitesInBulkUseCase,
            PreviewPrerequisiteRemovalUseCase previewPrerequisiteRemovalUseCase,
            UpdatePrerequisiteRequirementsUseCase updatePrerequisiteRequirementsUseCase,
            ListPlanPrerequisiteHistoryUseCase listPlanPrerequisiteHistoryUseCase,
            ListProgramSubjectPrerequisiteHistoryUseCase listProgramSubjectPrerequisiteHistoryUseCase) {
        this.addPrerequisitesInBulkUseCase = addPrerequisitesInBulkUseCase;
        this.previewPrerequisiteRemovalUseCase = previewPrerequisiteRemovalUseCase;
        this.updatePrerequisiteRequirementsUseCase = updatePrerequisiteRequirementsUseCase;
        this.listPlanPrerequisiteHistoryUseCase = listPlanPrerequisiteHistoryUseCase;
        this.listProgramSubjectPrerequisiteHistoryUseCase = listProgramSubjectPrerequisiteHistoryUseCase;
    }

    @PostMapping("/program-subjects/{id}/prerequisites/bulk")
    @RequiresPermission(code = "academicstructure.manage_programs")
    public BulkPrerequisiteResponse addInBulk(@PathVariable Long id,
                                              @Valid @RequestBody AddPrerequisitesInBulkRequest request) {
        return addPrerequisitesInBulkUseCase.addPrerequisitesInBulk(new AddPrerequisitesInBulkCommand(id, request));
    }

    @PutMapping("/program-subjects/prerequisites/{id}/requirements")
    @RequiresPermission(code = "academicstructure.manage_programs")
    public PrerequisiteResponse updateRequirements(@PathVariable Long id,
                                                   @Valid @RequestBody UpdatePrerequisiteRequirementsRequest request) {
        return updatePrerequisiteRequirementsUseCase.updatePrerequisiteRequirements(
                new UpdatePrerequisiteRequirementsCommand(id, request));
    }

    @GetMapping("/program-subjects/prerequisites/{id}/removal-preview")
    @RequiresPermission(code = "academicstructure.manage_programs")
    public PrerequisiteRemovalPreviewResponse previewRemoval(@PathVariable Long id) {
        return previewPrerequisiteRemovalUseCase.previewPrerequisiteRemoval(id);
    }

    @GetMapping("/curriculum-plans/{id}/prerequisite-history")
    @RequiresPermission(code = "academicstructure.manage_programs")
    public PageResponse<PrerequisiteHistoryEntryResponse> listPlanHistory(
            @PathVariable Long id, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return listPlanPrerequisiteHistoryUseCase.listPlanPrerequisiteHistory(
                new ListPrerequisiteHistoryCommand(id, page, size));
    }

    @GetMapping("/program-subjects/{id}/prerequisite-history")
    @RequiresPermission(code = "academicstructure.manage_programs")
    public PageResponse<PrerequisiteHistoryEntryResponse> listProgramSubjectHistory(
            @PathVariable Long id, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return listProgramSubjectPrerequisiteHistoryUseCase.listProgramSubjectPrerequisiteHistory(
                new ListPrerequisiteHistoryCommand(id, page, size));
    }
}
