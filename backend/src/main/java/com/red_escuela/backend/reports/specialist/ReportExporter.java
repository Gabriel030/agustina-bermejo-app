package com.red_escuela.backend.reports.specialist;

import com.red_escuela.backend.graduation.api.ReportDocument;
import com.red_escuela.backend.graduation.api.ReportDocumentRenderer;
import com.red_escuela.backend.graduation.api.ReportSignatoryView;
import com.red_escuela.backend.reports.domain.ReportType;
import com.red_escuela.backend.shared.export.ExportFrame;
import com.red_escuela.backend.shared.export.ExportTable;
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
    private final ReportDocumentRenderer documentRenderer;

    public ReportExporter(ListingExporter listingExporter, ReportFrameBuilder frameBuilder,
                          ReportDocumentRenderer documentRenderer) {
        this.listingExporter = listingExporter;
        this.frameBuilder = frameBuilder;
        this.documentRenderer = documentRenderer;
    }

    public ExportedFile export(ReportExportRequest request) {
        return listingExporter.export(new ListingExportRequest(request.listing(), request.fileBaseName(),
                request.type().label(), request.headers(), request.format(), request.includesPersonalData(),
                request.filtersDescription(), request.pageReader(),
                frameBuilder.build(request.type(), request.filtersDescription()), this::renderPdf));
    }

    private byte[] renderPdf(ExportTable table) {
        ExportFrame frame = table.frame();
        return documentRenderer.renderPdf(new ReportDocument(table.title(), frame.filtersDescription(), frame.issuedAt(),
                frame.institutionName(), table.headers(), table.rows(),
                frame.signers().stream()
                        .map(signer -> new ReportSignatoryView(null, signer.name(), signer.role(), signer.signaturePng()))
                        .toList()));
    }

    public record ReportExportRequest(ReportType type, AuditEntityType listing, String fileBaseName,
                                      List<String> headers, ExportFormat format, boolean includesPersonalData,
                                      String filtersDescription, BiFunction<Integer, Integer, ExportPage> pageReader) {
    }
}
