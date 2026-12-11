package com.red_escuela.backend.shared.export.service;

import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.export.*;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class ListingExporterTest {

    private final AuditTrail auditTrail = mock(AuditTrail.class);
    private final ListingExporter exporter = new ListingExporter(new ExportFileWriter(), auditTrail, 250);

    private BiFunction<Integer, Integer, ExportPage> source(int total) {
        return (page, size) -> {
            List<List<String>> rows = new ArrayList<>();
            for (int index = page * size; index < Math.min(total, (page + 1) * size); index++) {
                rows.add(List.of("Apellido " + index));
            }
            return new ExportPage(rows, total);
        };
    }

    private ListingExportRequest request(int total, boolean personalData) {
        return new ListingExportRequest(AuditEntityType.STUDENT_LISTING, "alumnos", "Padrón de alumnos",
                List.of("Apellido"), ExportFormat.XLSX, personalData, "estado=ACTIVE", source(total));
    }

    @Test
    void exportsEveryRowAcrossAllPagesNotJustTheFirstOne() throws Exception {
        ExportedFile file = exporter.export(request(230, false));

        try (var workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook(new java.io.ByteArrayInputStream(file.content()))) {
            assertThat(workbook.getSheetAt(0).getLastRowNum()).isEqualTo(230);
        }
        assertThat(file.filename()).startsWith("alumnos-").endsWith(".xlsx");
        assertThat(file.contentType()).isEqualTo(ExportFormat.XLSX.contentType());
    }

    @Test
    void aListingEqualToTheLimitIsExported() {
        assertThat(exporter.export(request(250, false)).content()).isNotEmpty();
    }

    @Test
    void aListingOverTheLimitIsRejectedWithTheLimitAndTheTotalAndNothingIsAudited() {
        assertThatThrownBy(() -> exporter.export(request(251, false)))
                .isInstanceOfSatisfying(ExportRowLimitExceededException.class,
                        exception -> assertThat(exception.details()).containsEntry("maxRows", 250L).containsEntry("totalRows", 251L));

        verify(auditTrail, never()).record(any());
    }

    @Test
    void anEmptyListingIsRejectedAndNothingIsAudited() {
        assertThatThrownBy(() -> exporter.export(request(0, false))).isInstanceOf(NothingToExportException.class);

        verify(auditTrail, never()).record(any());
    }

    @Test
    void theDownloadIsAuditedWithListingFiltersRowCountAndWhetherPersonalDataWentOut() {
        exporter.export(request(PageResponse.MAX_SIZE + 5, true));

        ArgumentCaptor<AuditRecord> captor = ArgumentCaptor.forClass(AuditRecord.class);
        verify(auditTrail).record(captor.capture());
        AuditRecord record = captor.getValue();
        assertThat(record.action()).isEqualTo(AuditAction.LISTING_EXPORTED);
        assertThat(record.entityType()).isEqualTo(AuditEntityType.STUDENT_LISTING);
        assertThat(record.afterValue()).isEqualTo("filas=105; formato=xlsx; datos personales=sí");
        assertThat(record.reason()).isEqualTo("estado=ACTIVE");
    }

    @Test
    void filterDescriptionSkipsBlankValuesAndFallsBackToNoFilters() {
        assertThat(ExportFilters.describe("estado", "ACTIVE", "búsqueda", " ", "alta", null)).isEqualTo("estado=ACTIVE");
        assertThat(ExportFilters.describe("búsqueda", null)).isEqualTo("sin filtros");
    }
}
