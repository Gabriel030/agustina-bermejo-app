package com.red_escuela.backend.enrollment.usecase.programenrollmentapplication;

import com.red_escuela.backend.enrollment.service.ProgramApplicationExportReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.export.ExportFilters;
import com.red_escuela.backend.shared.export.ExportPage;
import com.red_escuela.backend.shared.export.ExportedFile;
import com.red_escuela.backend.shared.export.ListingExportRequest;
import com.red_escuela.backend.shared.export.service.ListingExporter;

import java.util.function.BiFunction;

@UseCase
public class ExportProgramEnrollmentApplicationsService implements ExportProgramEnrollmentApplicationsUseCase {

    private final ProgramApplicationExportReader exportReader;
    private final ListingExporter listingExporter;

    public ExportProgramEnrollmentApplicationsService(ProgramApplicationExportReader exportReader, ListingExporter listingExporter) {
        this.exportReader = exportReader;
        this.listingExporter = listingExporter;
    }

    @Override
    public ExportedFile exportApplications(ExportProgramEnrollmentApplicationsCommand command) {
        BiFunction<Integer, Integer, ExportPage> pending = (page, size) ->
                exportReader.readPending(page, size, command.includePersonalData());
        BiFunction<Integer, Integer, ExportPage> resolved = (page, size) ->
                exportReader.readResolved(command.status(), command.search(), page, size, command.includePersonalData());
        return listingExporter.export(new ListingExportRequest(
                AuditEntityType.PROGRAM_APPLICATION_LISTING, "solicitudes-de-ingreso",
                command.pending() ? "Solicitudes de ingreso pendientes" : "Solicitudes de ingreso resueltas",
                ProgramApplicationExportReader.headers(command.includePersonalData()), command.format(),
                command.includePersonalData(),
                ExportFilters.describe("listado", command.pending() ? "pendientes" : "resueltas",
                        "estado", command.status(), "búsqueda", command.search()),
                command.pending() ? pending : resolved));
    }
}
