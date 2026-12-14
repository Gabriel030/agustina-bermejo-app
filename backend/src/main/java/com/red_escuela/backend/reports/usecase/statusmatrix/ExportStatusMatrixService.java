package com.red_escuela.backend.reports.usecase.statusmatrix;

import com.red_escuela.backend.enrollment.api.StatusMatrixReader;
import com.red_escuela.backend.enrollment.api.StatusMatrixView;
import com.red_escuela.backend.reports.domain.ReportType;
import com.red_escuela.backend.reports.specialist.ReportExporter;
import com.red_escuela.backend.reports.specialist.ReportExporter.ReportExportRequest;
import com.red_escuela.backend.reports.specialist.StatusMatrixRows;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.export.ExportFilters;
import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportPage;
import com.red_escuela.backend.shared.export.ExportedFile;

import java.util.ArrayList;
import java.util.List;

@UseCase
public class ExportStatusMatrixService implements ExportStatusMatrixUseCase {

    private final StatusMatrixReader reader;
    private final ReportExporter reportExporter;

    public ExportStatusMatrixService(StatusMatrixReader reader, ReportExporter reportExporter) {
        this.reader = reader;
        this.reportExporter = reportExporter;
    }

    @Override
    public ExportedFile exportStatusMatrix(StatusMatrixFilter filter, ExportFormat format, boolean includePersonalData) {
        StatusMatrixView view = reader.read(filter.toQuery());
        List<String> headers = new ArrayList<>(List.of("Alumno"));
        if (includePersonalData) {
            headers.add("DNI");
        }
        headers.addAll(List.of("Cohorte", "Año de ingreso"));
        view.subjects().forEach(subject -> headers.add(subject.name()));
        headers.add("Aprobadas");
        List<List<String>> rows = view.rows().stream().map(row -> StatusMatrixRows.exportRowOf(row, includePersonalData)).toList();
        return reportExporter.export(new ReportExportRequest(ReportType.STATUS_MATRIX, AuditEntityType.STATUS_MATRIX_LISTING,
                "matriz-de-estados", headers, format, includePersonalData, describe(filter),
                (page, size) -> pageOf(rows, page, size)));
    }

    private ExportPage pageOf(List<List<String>> rows, int page, int size) {
        int from = (int) Math.min((long) page * size, rows.size());
        int to = Math.min(from + size, rows.size());
        return new ExportPage(rows.subList(from, to), rows.size());
    }

    private String describe(StatusMatrixFilter filter) {
        return ExportFilters.describe("plan", String.valueOf(filter.planId()),
                "materias pendientes", filter.remainingSubjects() ? "sí" : null,
                "finales pendientes", filter.pendingFinals() ? "sí" : null,
                "recursantes", filter.retakes() ? "sí" : null,
                "celda", filter.cell(), "búsqueda", filter.search(),
                "cohorte", filter.cohortId() == null ? null : String.valueOf(filter.cohortId()),
                "año de ingreso", filter.entryYear() == null ? null : String.valueOf(filter.entryYear()),
                "orden", filter.sort());
    }
}
