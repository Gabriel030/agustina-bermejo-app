package com.red_escuela.backend.reports.usecase.studentroster;

import com.red_escuela.backend.enrollment.api.StudentRosterReader;
import com.red_escuela.backend.reports.domain.ReportType;
import com.red_escuela.backend.reports.domain.StudentConditionFilter;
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
public class ExportStudentRosterService implements ExportStudentRosterUseCase {

    private final StudentRosterReader reader;
    private final StudentConditionResolver conditionResolver;
    private final ReportExporter reportExporter;

    public ExportStudentRosterService(StudentRosterReader reader, StudentConditionResolver conditionResolver,
                                      ReportExporter reportExporter) {
        this.reader = reader;
        this.conditionResolver = conditionResolver;
        this.reportExporter = reportExporter;
    }

    @Override
    public ExportedFile exportStudentRoster(StudentRosterFilter filter, ExportFormat format, boolean includePersonalData) {
        StudentConditionFilter conditionFilter = filter.conditionFilter();
        List<StudentRosterEntry> entries = conditionResolver.entriesOf(reader.read(filter.toQuery())).stream()
                .filter(entry -> conditionFilter.accepts(entry.condition()))
                .toList();
        List<List<String>> rows = entries.stream()
                .map(entry -> StudentRosterRows.rosterExportRowOf(entry, includePersonalData))
                .toList();
        return reportExporter.export(new ReportExportRequest(ReportType.STUDENT_ROSTER, AuditEntityType.STUDENT_ROSTER_LISTING,
                "nomina-de-alumnos", StudentRosterRows.rosterHeaders(includePersonalData), format, includePersonalData,
                describe(filter, conditionFilter), (page, size) -> StudentRosterRows.exportPageOf(rows, page, size)));
    }

    private String describe(StudentRosterFilter filter, StudentConditionFilter conditionFilter) {
        return ExportFilters.describe("plan", String.valueOf(filter.planId()),
                "condición", conditionFilter.name(), "búsqueda", filter.search(),
                "cohorte", filter.cohortId() == null ? null : String.valueOf(filter.cohortId()),
                "año de ingreso", filter.entryYear() == null ? null : String.valueOf(filter.entryYear()),
                "orden", filter.sort());
    }
}
