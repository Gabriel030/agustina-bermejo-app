package com.red_escuela.backend.reports.controller;

import com.red_escuela.backend.reports.dto.RegularNotAttendingResponse;
import com.red_escuela.backend.reports.usecase.regularnotattending.ExportRegularNotAttendingUseCase;
import com.red_escuela.backend.reports.usecase.regularnotattending.GetRegularNotAttendingUseCase;
import com.red_escuela.backend.reports.usecase.regularnotattending.RegularNotAttendingFilter;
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
public class RegularNotAttendingController {

    private final GetRegularNotAttendingUseCase getRegularNotAttendingUseCase;
    private final ExportRegularNotAttendingUseCase exportRegularNotAttendingUseCase;
    private final ExportPersonalDataVisibility exportPersonalDataVisibility;

    public RegularNotAttendingController(GetRegularNotAttendingUseCase getRegularNotAttendingUseCase,
                                         ExportRegularNotAttendingUseCase exportRegularNotAttendingUseCase,
                                         ExportPersonalDataVisibility exportPersonalDataVisibility) {
        this.getRegularNotAttendingUseCase = getRegularNotAttendingUseCase;
        this.exportRegularNotAttendingUseCase = exportRegularNotAttendingUseCase;
        this.exportPersonalDataVisibility = exportPersonalDataVisibility;
    }

    @GetMapping("/reports/regular-not-attending")
    @RequiresPermission(code = "reports.read_regular_not_attending")
    public RegularNotAttendingResponse regularNotAttending(
            @RequestParam Long planId,
            @RequestParam(required = false) Long cohortId,
            @RequestParam(required = false) Integer entryYear,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return getRegularNotAttendingUseCase.getRegularNotAttending(
                new RegularNotAttendingFilter(planId, cohortId, entryYear, q, sort), page, size);
    }

    @GetMapping("/reports/regular-not-attending/export")
    @PreAuthorize("@permissionGate.allows(authentication, 'reports.read_regular_not_attending') and @permissionGate.allows(authentication, 'reports.export')")
    public ResponseEntity<byte[]> export(
            @RequestParam Long planId,
            @RequestParam(required = false) Long cohortId,
            @RequestParam(required = false) Integer entryYear,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String sort,
            @RequestParam String format) {
        return ExportedFileResponse.of(exportRegularNotAttendingUseCase.exportRegularNotAttending(
                new RegularNotAttendingFilter(planId, cohortId, entryYear, q, sort), ExportFormat.parse(format),
                exportPersonalDataVisibility.currentActorSeesPersonalData()));
    }
}
