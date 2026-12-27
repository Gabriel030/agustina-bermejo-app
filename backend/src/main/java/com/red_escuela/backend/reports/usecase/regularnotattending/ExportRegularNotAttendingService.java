package com.red_escuela.backend.reports.usecase.regularnotattending;

import com.red_escuela.backend.enrollment.api.StudentRosterReader;
import com.red_escuela.backend.reports.domain.ReportType;
import com.red_escuela.backend.reports.domain.StudentRosterEntry;
import com.red_escuela.backend.reports.specialist.ReportExporter;
import com.red_escuela.backend.reports.specialist.ReportExporter.ReportExportRequest;
import com.red_escuela.backend.reports.specialist.StudentConditionResolver;
import com.red_escuela.backend.reports.specialist.StudentRosterRows;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.export.ExportFilters;
import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportedFile;

import java.util.List;

@UseCase
public class ExportRegularNotAttendingService implements ExportRegularNotAttendingUseCase {

    private final StudentRosterReader reader;
    private final StudentConditionResolver conditionResolver;
    private final ReportExporter reportExporter;

    public ExportRegularNotAttendingService(StudentRosterReader reader, StudentConditionResolver conditionResolver,
                                            ReportExporter reportExporter) {
        this.reader = reader;
        this.conditionResolver = conditionResolver;
        this.reportExporter = reportExporter;
    }

    @Override
    public ExportedFile exportRegularNotAttending(RegularNotAttendingFilter filter, ExportFormat format, boolean includePersonalData) {
        List<StudentRosterEntry> entries = conditionResolver.entriesOf(reader.read(filter.toQuery())).stream()
                .filter(StudentRosterEntry::isRegularAndNotAttending)
                .toList();
        List<List<String>> rows = entries.stream()
                .map(entry -> StudentRosterRows.regularNotAttendingExportRowOf(entry, includePersonalData))
                .toList();
        return reportExporter.export(new ReportExportRequest(ReportType.REGULAR_STUDENTS_NOT_ATTENDING,
                AuditEntityType.REGULAR_NOT_ATTENDING_LISTING, "alumnos-regulares-sin-cursar",
                StudentRosterRows.regularNotAttendingHeaders(includePersonalData), format, includePersonalData,
                describe(filter), (page, size) -> StudentRosterRows.exportPageOf(rows, page, size)));
    }

    private String describe(RegularNotAttendingFilter filter) {
        return ExportFilters.describe("plan", String.valueOf(filter.planId()), "búsqueda", filter.search(),
                "cohorte", filter.cohortId() == null ? null : String.valueOf(filter.cohortId()),
                "año de ingreso", filter.entryYear() == null ? null : String.valueOf(filter.entryYear()),
                "orden", filter.sort());
    }
}
