package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.specialist.StudentExportReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.export.ExportFilters;
import com.red_escuela.backend.shared.export.ExportedFile;
import com.red_escuela.backend.shared.export.ListingExportRequest;
import com.red_escuela.backend.shared.export.service.ListingExporter;

@UseCase
public class ExportStudentsService implements ExportStudentsUseCase {

    private final StudentExportReader exportReader;
    private final ListingExporter listingExporter;

    public ExportStudentsService(StudentExportReader exportReader, ListingExporter listingExporter) {
        this.exportReader = exportReader;
        this.listingExporter = listingExporter;
    }

    @Override
    public ExportedFile exportStudents(ExportStudentsCommand command) {
        return listingExporter.export(new ListingExportRequest(
                AuditEntityType.STUDENT_LISTING, "alumnos", "Padrón de alumnos",
                StudentExportReader.headers(command.includePersonalData()), command.format(), command.includePersonalData(),
                ExportFilters.describe("estado", command.status() == null ? null : command.status().name(),
                        "alta", command.onboardingStatus(), "búsqueda", command.search(),
                        "cohorte", command.withoutCohort() ? "sin cohorte" : command.cohort()),
                (page, size) -> exportReader.readPage(command.status(), command.onboardingStatus(), command.search(),
                        command.cohort(), command.withoutCohort(), page, size, command.includePersonalData())));
    }
}
