package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.service.ProspectExportReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.export.ExportFilters;
import com.red_escuela.backend.shared.export.ExportedFile;
import com.red_escuela.backend.shared.export.ListingExportRequest;
import com.red_escuela.backend.shared.export.service.ListingExporter;

@UseCase
public class ExportProspectsService implements ExportProspectsUseCase {

    private final ProspectExportReader exportReader;
    private final ListingExporter listingExporter;

    public ExportProspectsService(ProspectExportReader exportReader, ListingExporter listingExporter) {
        this.exportReader = exportReader;
        this.listingExporter = listingExporter;
    }

    @Override
    public ExportedFile exportProspects(ExportProspectsCommand command) {
        return listingExporter.export(new ListingExportRequest(
                AuditEntityType.PROSPECT_LISTING, "interesados", "Interesados",
                ProspectExportReader.headers(command.includePersonalData()), command.format(), command.includePersonalData(),
                ExportFilters.describe("búsqueda", command.search()),
                (page, size) -> exportReader.readPage(command.search(), page, size, command.includePersonalData())));
    }
}
