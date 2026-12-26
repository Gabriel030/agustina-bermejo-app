package com.red_escuela.backend.reports.controller;

import com.red_escuela.backend.reports.dto.StudentRosterResponse;
import com.red_escuela.backend.reports.usecase.studentroster.ExportStudentRosterUseCase;
import com.red_escuela.backend.reports.usecase.studentroster.GetStudentRosterUseCase;
import com.red_escuela.backend.reports.usecase.studentroster.StudentRosterFilter;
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
public class StudentRosterController {

    private final GetStudentRosterUseCase getStudentRosterUseCase;
    private final ExportStudentRosterUseCase exportStudentRosterUseCase;
    private final ExportPersonalDataVisibility exportPersonalDataVisibility;

    public StudentRosterController(GetStudentRosterUseCase getStudentRosterUseCase,
                                   ExportStudentRosterUseCase exportStudentRosterUseCase,
                                   ExportPersonalDataVisibility exportPersonalDataVisibility) {
        this.getStudentRosterUseCase = getStudentRosterUseCase;
        this.exportStudentRosterUseCase = exportStudentRosterUseCase;
        this.exportPersonalDataVisibility = exportPersonalDataVisibility;
    }

    @GetMapping("/reports/student-roster")
    @RequiresPermission(code = "reports.read_student_roster")
    public StudentRosterResponse studentRoster(
            @RequestParam Long planId,
            @RequestParam(required = false) Long cohortId,
            @RequestParam(required = false) Integer entryYear,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String condition,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return getStudentRosterUseCase.getStudentRoster(new StudentRosterFilter(planId, cohortId, entryYear, q, condition, sort),
                page, size);
    }

    @GetMapping("/reports/student-roster/export")
    @PreAuthorize("@permissionGate.allows(authentication, 'reports.read_student_roster') and @permissionGate.allows(authentication, 'reports.export')")
    public ResponseEntity<byte[]> export(
            @RequestParam Long planId,
            @RequestParam(required = false) Long cohortId,
            @RequestParam(required = false) Integer entryYear,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String condition,
            @RequestParam(required = false) String sort,
            @RequestParam String format) {
        return ExportedFileResponse.of(exportStudentRosterUseCase.exportStudentRoster(
                new StudentRosterFilter(planId, cohortId, entryYear, q, condition, sort), ExportFormat.parse(format),
                exportPersonalDataVisibility.currentActorSeesPersonalData()));
    }
}
