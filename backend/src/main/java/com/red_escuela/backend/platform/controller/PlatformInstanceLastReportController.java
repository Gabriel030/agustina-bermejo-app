package com.red_escuela.backend.platform.controller;

import com.red_escuela.backend.platform.dto.InstanceLastReportResponse;
import com.red_escuela.backend.platform.usecase.FindInstanceLastReportUseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformInstanceLastReportController {

    private final FindInstanceLastReportUseCase findInstanceLastReport;

    public PlatformInstanceLastReportController(FindInstanceLastReportUseCase findInstanceLastReport) {
        this.findInstanceLastReport = findInstanceLastReport;
    }

    @GetMapping("/platform/institutes/{instituteId}/last-report")
    public InstanceLastReportResponse findLastReport(@PathVariable Long instituteId) {
        return InstanceLastReportResponse.of(findInstanceLastReport.findInstanceLastReport(instituteId));
    }
}
