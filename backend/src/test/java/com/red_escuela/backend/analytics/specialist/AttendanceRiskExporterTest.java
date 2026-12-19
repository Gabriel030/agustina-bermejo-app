package com.red_escuela.backend.analytics.specialist;

import com.red_escuela.backend.attendance.api.AttendanceRiskPageView;
import com.red_escuela.backend.attendance.api.AttendanceRiskReader;
import com.red_escuela.backend.attendance.api.AttendanceRiskScope;
import com.red_escuela.backend.attendance.api.AttendanceRiskScopeResolver;
import com.red_escuela.backend.attendance.api.AttendanceRiskSort;
import com.red_escuela.backend.attendance.api.AttendanceRiskStatus;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ListingExportRequest;
import com.red_escuela.backend.shared.export.service.ListingExporter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AttendanceRiskExporterTest {

    private final AttendanceRiskReader reader = mock(AttendanceRiskReader.class);
    private final AttendanceRiskScopeResolver scopeResolver = mock(AttendanceRiskScopeResolver.class);
    private final ListingExporter listingExporter = mock(ListingExporter.class);
    private final AttendanceRiskExporter exporter = new AttendanceRiskExporter(reader, scopeResolver, listingExporter);

    @Test
    void theExportReadsWithTheScopeOfTheCurrentUserAndIsAuditedWithItsFilters() {
        AttendanceRiskScope scope = mock(AttendanceRiskScope.class);
        when(scopeResolver.scopeForCurrentUser(7L, 3L, AttendanceRiskStatus.FREE)).thenReturn(scope);
        when(reader.readProgramEnrollmentRiskPage(eq(scope), eq("pérez"), eq(AttendanceRiskSort.STUDENT), eq(true), eq(0), any(Integer.class)))
                .thenReturn(new AttendanceRiskPageView(List.of(), 0));

        exporter.export(7L, 3L, AttendanceRiskStatus.FREE, "pérez", AttendanceRiskSort.STUDENT, true);

        ArgumentCaptor<ListingExportRequest> captor = ArgumentCaptor.forClass(ListingExportRequest.class);
        verify(listingExporter).export(captor.capture());
        ListingExportRequest request = captor.getValue();
        assertThat(request.listing()).isEqualTo(AuditEntityType.ATTENDANCE_RISK_LISTING);
        assertThat(request.format()).isEqualTo(ExportFormat.CSV);
        assertThat(request.filtersDescription())
                .isEqualTo("carrera=7; período=3; situación=FREE; búsqueda=pérez; orden=STUDENT descendente");
        assertThat(request.pageReader().apply(0, 100).totalElements()).isZero();
        verify(reader).readProgramEnrollmentRiskPage(eq(scope), eq("pérez"), eq(AttendanceRiskSort.STUDENT), eq(true), eq(0), any(Integer.class));
    }
}
