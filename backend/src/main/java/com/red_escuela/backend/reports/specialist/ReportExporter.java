package com.red_escuela.backend.reports.specialist;

import com.red_escuela.backend.reports.domain.ReportType;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportPage;
import com.red_escuela.backend.shared.export.ExportedFile;
import com.red_escuela.backend.shared.export.ListingExportRequest;
import com.red_escuela.backend.shared.export.service.ListingExporter;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.BiFunction;

@Component
public class ReportExporter {

    private final ListingExporter listingExporter;
    private final ReportFrameBuilder frameBuilder;

    public ReportExporter(ListingExporter listingExporter, ReportFrameBuilder frameBuilder) {
        this.listingExporter = listingExporter;
        this.frameBuilder = frameBuilder;
    }

    public ExportedFile export(ReportExportRequest request) {
        return listingExporter.export(new ListingExportRequest(request.listing(), request.fileBaseName(),
                request.type().label(), request.headers(), request.format(), request.includesPersonalData(),
                request.filtersDescription(), request.pageReader(),
                frameBuilder.build(request.type(), request.filtersDescription())));
    }

    public record ReportExportRequest(ReportType type, AuditEntityType listing, String fileBaseName,
                                      List<String> headers, ExportFormat format, boolean includesPersonalData,
                                      String filtersDescription, BiFunction<Integer, Integer, ExportPage> pageReader) {
    }
}
