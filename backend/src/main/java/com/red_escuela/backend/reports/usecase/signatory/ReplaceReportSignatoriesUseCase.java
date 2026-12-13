package com.red_escuela.backend.reports.usecase.signatory;

import com.red_escuela.backend.reports.dto.ReportSignatoriesResponse;

public interface ReplaceReportSignatoriesUseCase {

    ReportSignatoriesResponse replaceReportSignatories(ReplaceReportSignatoriesCommand command);
}
