package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.specialist.StudentSearchFilters;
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
        StudentSearchFilters filters = command.filters();
        return listingExporter.export(new ListingExportRequest(
                AuditEntityType.STUDENT_LISTING, "alumnos", "Padrón de alumnos",
                StudentExportReader.headers(command.includePersonalData()), command.format(), command.includePersonalData(),
                describeFilters(filters),
                (page, size) -> exportReader.readPage(filters, page, size, command.includePersonalData())));
    }

    private static String describeFilters(StudentSearchFilters filters) {
        return ExportFilters.describe(
                "estado", name(filters.status()),
                "alta", filters.onboardingStatus(),
                "búsqueda", filters.search(),
                "cohorte", filters.withoutCohort() ? "sin cohorte" : filters.cohort(),
                "documentación", filters.missingDocuments() ? "con faltantes" : null,
                "carrera", filters.career(),
                "carrera (id)", filters.programId() == null ? null : filters.programId().toString(),
                "estado de inscripción", name(filters.enrollmentStatus()),
                "edad desde", filters.ageFrom() == null ? null : filters.ageFrom().toString(),
                "edad hasta", filters.ageTo() == null ? null : filters.ageTo().toString(),
                "sexo", name(filters.sex()));
    }

    private static String name(Enum<?> value) {
        return value == null ? null : value.name();
    }
}
