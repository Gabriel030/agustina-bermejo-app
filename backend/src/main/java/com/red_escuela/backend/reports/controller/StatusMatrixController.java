package com.red_escuela.backend.reports.controller;

import com.red_escuela.backend.reports.dto.StatusMatrixResponse;
import com.red_escuela.backend.reports.usecase.statusmatrix.ExportStatusMatrixUseCase;
import com.red_escuela.backend.reports.usecase.statusmatrix.GetStatusMatrixUseCase;
import com.red_escuela.backend.reports.usecase.statusmatrix.StatusMatrixFilter;
import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportPersonalDataVisibility;
import com.red_escuela.backend.shared.export.ExportedFileResponse;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StatusMatrixController {

    private final GetStatusMatrixUseCase getStatusMatrixUseCase;
    private final ExportStatusMatrixUseCase exportStatusMatrixUseCase;
    private final ExportPersonalDataVisibility exportPersonalDataVisibility;

    public StatusMatrixController(GetStatusMatrixUseCase getStatusMatrixUseCase,
                                  ExportStatusMatrixUseCase exportStatusMatrixUseCase,
                                  ExportPersonalDataVisibility exportPersonalDataVisibility) {
        this.getStatusMatrixUseCase = getStatusMatrixUseCase;
        this.exportStatusMatrixUseCase = exportStatusMatrixUseCase;
        this.exportPersonalDataVisibility = exportPersonalDataVisibility;
    }

    @GetMapping("/reports/status-matrix")
    @RequiresPermission(code = "reports.read_status_matrix")
    public StatusMatrixResponse statusMatrix(
            @RequestParam Long planId,
            @RequestParam(defaultValue = "false") boolean remainingSubjects,
            @RequestParam(defaultValue = "false") boolean pendingFinals,
            @RequestParam(defaultValue = "false") boolean retakes,
            @RequestParam(required = false) String cell,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long cohortId,
            @RequestParam(required = false) Integer entryYear,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return getStatusMatrixUseCase.getStatusMatrix(new StatusMatrixFilter(planId, remainingSubjects, pendingFinals, retakes,
                cell, q, cohortId, entryYear, sort), page, size);
    }

    @GetMapping("/reports/status-matrix/export")
    @PreAuthorize("@permissionGate.allows(authentication, 'reports.read_status_matrix') and @permissionGate.allows(authentication, 'reports.export')")
    public ResponseEntity<byte[]> export(
            @RequestParam Long planId,
            @RequestParam(defaultValue = "false") boolean remainingSubjects,
            @RequestParam(defaultValue = "false") boolean pendingFinals,
            @RequestParam(defaultValue = "false") boolean retakes,
            @RequestParam(required = false) String cell,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long cohortId,
            @RequestParam(required = false) Integer entryYear,
            @RequestParam(required = false) String sort,
            @RequestParam String format) {
        return ExportedFileResponse.of(exportStatusMatrixUseCase.exportStatusMatrix(new StatusMatrixFilter(planId,
                remainingSubjects, pendingFinals, retakes, cell, q, cohortId, entryYear, sort), ExportFormat.parse(format),
                exportPersonalDataVisibility.currentActorSeesPersonalData()));
    }
}
