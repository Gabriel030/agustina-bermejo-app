package com.red_escuela.backend.reports.controller;

import com.red_escuela.backend.reports.domain.ReportType;
import com.red_escuela.backend.reports.dto.ReplaceReportSignatoriesRequest;
import com.red_escuela.backend.reports.dto.ReportSignatoriesResponse;
import com.red_escuela.backend.reports.usecase.signatory.GetReportSignatoriesUseCase;
import com.red_escuela.backend.reports.usecase.signatory.ReplaceReportSignatoriesCommand;
import com.red_escuela.backend.reports.usecase.signatory.ReplaceReportSignatoriesUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReportSignatoryController {

    private final GetReportSignatoriesUseCase getReportSignatoriesUseCase;
    private final ReplaceReportSignatoriesUseCase replaceReportSignatoriesUseCase;

    public ReportSignatoryController(GetReportSignatoriesUseCase getReportSignatoriesUseCase,
                                     ReplaceReportSignatoriesUseCase replaceReportSignatoriesUseCase) {
        this.getReportSignatoriesUseCase = getReportSignatoriesUseCase;
        this.replaceReportSignatoriesUseCase = replaceReportSignatoriesUseCase;
    }

    @GetMapping("/reports/{type}/signatories")
    @RequiresPermission(code = "reports.read")
    public ReportSignatoriesResponse getReportSignatories(@PathVariable ReportType type) {
        return getReportSignatoriesUseCase.getReportSignatories(type);
    }

    @PutMapping("/reports/{type}/signatories")
    @RequiresPermission(code = "reports.configure_signatories")
    public ReportSignatoriesResponse replaceReportSignatories(@PathVariable ReportType type,
                                                              @Valid @RequestBody ReplaceReportSignatoriesRequest request) {
        return replaceReportSignatoriesUseCase.replaceReportSignatories(
                new ReplaceReportSignatoriesCommand(type, request.firstSignatoryId(), request.secondSignatoryId()));
    }
}
