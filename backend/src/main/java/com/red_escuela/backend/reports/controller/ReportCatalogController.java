package com.red_escuela.backend.reports.controller;

import com.red_escuela.backend.reports.dto.ReportCatalogResponse;
import com.red_escuela.backend.reports.usecase.catalog.ListReportCatalogUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReportCatalogController {

    private final ListReportCatalogUseCase listReportCatalogUseCase;

    public ReportCatalogController(ListReportCatalogUseCase listReportCatalogUseCase) {
        this.listReportCatalogUseCase = listReportCatalogUseCase;
    }

    @GetMapping("/reports/catalog")
    @RequiresPermission(code = "reports.read")
    public ReportCatalogResponse listReportCatalog() {
        return listReportCatalogUseCase.listReportCatalog();
    }
}
