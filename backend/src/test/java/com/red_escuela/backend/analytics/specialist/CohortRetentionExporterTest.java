package com.red_escuela.backend.analytics.specialist;

import com.red_escuela.backend.analytics.dto.CohortRetentionItemResponse;
import com.red_escuela.backend.analytics.dto.CohortRetentionResponse;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportPage;
import com.red_escuela.backend.shared.export.ListingExportRequest;
import com.red_escuela.backend.shared.export.service.ListingExporter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CohortRetentionExporterTest {

    private final CohortRetentionLister lister = mock(CohortRetentionLister.class);
    private final ListingExporter listingExporter = mock(ListingExporter.class);
    private final CohortRetentionExporter exporter = new CohortRetentionExporter(lister, listingExporter);

    @Test
    void theExportIsAuditedAsACsvListingWithTheProgramFilter() {
        when(lister.list(7L)).thenReturn(new CohortRetentionResponse(List.of(new CohortRetentionItemResponse(1, "2025-1C", 7,
                "Programación", 40, 30, 0, 4, 6, Percentage.ofPoints(new BigDecimal("90")), 34.5, 33.0, 30.0, 36.0, 3, 35, 20, true, false))));

        exporter.export(7L);

        ListingExportRequest request = captureRequest();
        assertThat(request.listing()).isEqualTo(AuditEntityType.COHORT_RETENTION_LISTING);
        assertThat(request.format()).isEqualTo(ExportFormat.CSV);
        assertThat(request.filtersDescription()).isEqualTo("carrera=7");
        ExportPage page = request.pageReader().apply(0, 100);
        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.rows().get(0)).containsExactly("2025-1C", "Programación", "40", "30", "0", "4", "6", "90", "34.5", "Sí", "No");
    }

    @Test
    void withoutProgramTheFiltersAreDescribedAsNone() {
        when(lister.list(null)).thenReturn(new CohortRetentionResponse(List.of()));

        exporter.export(null);

        assertThat(captureRequest().filtersDescription()).isEqualTo("sin filtros");
    }

    private ListingExportRequest captureRequest() {
        ArgumentCaptor<ListingExportRequest> captor = ArgumentCaptor.forClass(ListingExportRequest.class);
        verify(listingExporter).export(captor.capture());
        return captor.getValue();
    }
}
