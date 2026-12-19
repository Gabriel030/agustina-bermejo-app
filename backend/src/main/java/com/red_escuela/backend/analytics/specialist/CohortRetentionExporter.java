package com.red_escuela.backend.analytics.specialist;

import com.red_escuela.backend.analytics.dto.CohortRetentionItemResponse;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.export.ExportFilters;
import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportPage;
import com.red_escuela.backend.shared.export.ExportedFile;
import com.red_escuela.backend.shared.export.ListingExportRequest;
import com.red_escuela.backend.shared.export.service.ListingExporter;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CohortRetentionExporter {

    private static final List<String> HEADERS = List.of("Cohorte", "Carrera", "Inscriptos", "Activos", "Egresados",
            "Abandono", "Otras bajas", "Retención (%)", "Meses promedio a egreso", "Incluye datos importados", "Datos insuficientes");

    private final CohortRetentionLister cohortRetentionLister;
    private final ListingExporter listingExporter;

    public CohortRetentionExporter(CohortRetentionLister cohortRetentionLister, ListingExporter listingExporter) {
        this.cohortRetentionLister = cohortRetentionLister;
        this.listingExporter = listingExporter;
    }

    public ExportedFile export(Long programId) {
        List<List<String>> rows = cohortRetentionLister.list(programId).cohorts().stream()
                .map(CohortRetentionExporter::toRow)
                .toList();
        return listingExporter.export(new ListingExportRequest(AuditEntityType.COHORT_RETENTION_LISTING,
                "retencion-por-cohorte", "Retención por cohorte", HEADERS, ExportFormat.CSV, false,
                ExportFilters.describe("carrera", programId == null ? null : String.valueOf(programId)),
                (page, size) -> pageOf(rows, page, size)));
    }

    private static ExportPage pageOf(List<List<String>> rows, int page, int size) {
        int from = (int) Math.min((long) page * size, rows.size());
        int to = Math.min(from + size, rows.size());
        return new ExportPage(rows.subList(from, to), rows.size());
    }

    private static List<String> toRow(CohortRetentionItemResponse item) {
        return List.of(item.cohortCode(), item.programName(), String.valueOf(item.enrolled()), String.valueOf(item.active()),
                String.valueOf(item.graduated()), String.valueOf(item.droppedOut()), String.valueOf(item.otherWithdrawn()),
                item.retentionPercent() == null ? "" : item.retentionPercent().points().stripTrailingZeros().toPlainString(),
                item.averageMonthsToGraduation() == null ? "" : String.valueOf(item.averageMonthsToGraduation()),
                item.includesImportedData() ? "Sí" : "No", item.insufficientData() ? "Sí" : "No");
    }
}
