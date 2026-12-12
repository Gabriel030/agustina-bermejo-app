package com.red_escuela.backend.reports.usecase.signatory;

import com.red_escuela.backend.reports.domain.ReportType;

public record ReplaceReportSignatoriesCommand(ReportType type, Long firstSignatoryId, Long secondSignatoryId) {
}
