package com.red_escuela.backend.analytics.specialist;

import com.red_escuela.backend.attendance.api.AttendanceRiskPageView;
import com.red_escuela.backend.attendance.api.AttendanceRiskReader;
import com.red_escuela.backend.attendance.api.AttendanceRiskRowView;
import com.red_escuela.backend.attendance.api.AttendanceRiskScope;
import com.red_escuela.backend.attendance.api.AttendanceRiskScopeResolver;
import com.red_escuela.backend.attendance.api.AttendanceRiskSort;
import com.red_escuela.backend.attendance.api.AttendanceRiskStatus;
import com.red_escuela.backend.identity.api.StudentAttendanceRisk;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.export.ExportFilters;
import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportPage;
import com.red_escuela.backend.shared.export.ExportedFile;
import com.red_escuela.backend.shared.export.ListingExportRequest;
import com.red_escuela.backend.shared.export.service.ListingExporter;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AttendanceRiskExporter {

    private static final List<String> HEADERS = List.of("Apellido", "Nombre", "DNI", "Carrera", "Materia", "Comisión",
            "Situación", "Inasistencias (%)", "Máximo permitido (%)", "Clases dictadas", "Inasistencias computables",
            "Inasistencias restantes", "Última clase");

    private final AttendanceRiskReader attendanceRiskReader;
    private final AttendanceRiskScopeResolver attendanceRiskScopeResolver;
    private final ListingExporter listingExporter;

    public AttendanceRiskExporter(AttendanceRiskReader attendanceRiskReader,
                                  AttendanceRiskScopeResolver attendanceRiskScopeResolver, ListingExporter listingExporter) {
        this.attendanceRiskReader = attendanceRiskReader;
        this.attendanceRiskScopeResolver = attendanceRiskScopeResolver;
        this.listingExporter = listingExporter;
    }

    public ExportedFile export(Long programId, Long termId, AttendanceRiskStatus status, String query, AttendanceRiskSort sort,
                               boolean descending) {
        var scope = attendanceRiskScopeResolver.scopeForCurrentUser(programId, termId, status);
        return listingExporter.export(new ListingExportRequest(AuditEntityType.ATTENDANCE_RISK_LISTING, "alumnos-en-riesgo",
                "Alumnos en riesgo de asistencia", HEADERS, ExportFormat.CSV, true,
                ExportFilters.describe("carrera", programId == null ? null : String.valueOf(programId),
                        "período", termId == null ? null : String.valueOf(termId),
                        "situación", status == null ? null : status.name(), "búsqueda", query,
                        "orden", sort == null ? null : sort.name() + (descending ? " descendente" : " ascendente")),
                (page, size) -> readPage(scope, query, sort, descending, page, size)));
    }

    private ExportPage readPage(AttendanceRiskScope scope, String query,
                                AttendanceRiskSort sort, boolean descending, int page, int size) {
        AttendanceRiskPageView view = attendanceRiskReader.readProgramEnrollmentRiskPage(scope, query, sort, descending, page,
                Math.min(size, AttendanceRiskReader.MAX_PAGE_SIZE));
        return new ExportPage(view.rows().stream().map(AttendanceRiskExporter::toRow).toList(), view.totalElements());
    }

    private static List<String> toRow(AttendanceRiskRowView row) {
        return List.of(row.lastName(), row.firstName(), row.documentNumber(), row.programName(), row.subjectName(),
                row.sectionName(), row.risk() == StudentAttendanceRisk.FREE ? "Libre" : "Cerca del límite",
                points(row.standing().absencePercent()), points(row.standing().maxAbsencePercent()),
                String.valueOf(row.standing().classesHeld()), String.valueOf(row.standing().countableAbsences()),
                row.standing().remainingAbsences() == null ? "" : String.valueOf(row.standing().remainingAbsences()),
                row.lastClassDate() == null ? "" : row.lastClassDate().toString());
    }

    private static String points(Percentage percentage) {
        return percentage == null ? "" : percentage.points().stripTrailingZeros().toPlainString();
    }
}
