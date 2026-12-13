package com.red_escuela.backend.reports.usecase.catalog;

import com.red_escuela.backend.reports.dto.ReportCatalogResponse;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListReportCatalogService implements ListReportCatalogUseCase {

    @Override
    public ReportCatalogResponse listReportCatalog() {
        return ReportCatalogResponse.current();
    }
}
