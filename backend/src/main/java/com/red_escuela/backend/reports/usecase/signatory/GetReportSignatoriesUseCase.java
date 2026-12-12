package com.red_escuela.backend.reports.usecase.signatory;

import com.red_escuela.backend.reports.domain.ReportType;
import com.red_escuela.backend.reports.dto.ReportSignatoriesResponse;

public interface GetReportSignatoriesUseCase {

    ReportSignatoriesResponse getReportSignatories(ReportType type);
}
