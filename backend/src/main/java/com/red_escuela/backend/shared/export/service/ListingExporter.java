package com.red_escuela.backend.shared.export.service;

import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.export.ExportFileWriter;
import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportPage;
import com.red_escuela.backend.shared.export.ExportRowLimitExceededException;
import com.red_escuela.backend.shared.export.ExportTable;
import com.red_escuela.backend.shared.export.ExportedFile;
import com.red_escuela.backend.shared.export.ListingExportRequest;
import com.red_escuela.backend.shared.export.NothingToExportException;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Component
public class ListingExporter {

    private static final long NO_AUDITED_ENTITY = 0L;

    private final ExportFileWriter fileWriter;
    private final AuditTrail auditTrail;
    private final long maxRows;

    public ListingExporter(ExportFileWriter fileWriter, AuditTrail auditTrail,
                           @Value("${app.export.max-rows:20000}") long maxRows) {
        this.fileWriter = fileWriter;
        this.auditTrail = auditTrail;
        this.maxRows = maxRows;
    }

    @Transactional
    public ExportedFile export(ListingExportRequest request) {
        ExportPage first = request.pageReader().apply(0, PageResponse.MAX_SIZE);
        if (first.totalElements() == 0) {
            throw new NothingToExportException();
        }
        if (first.totalElements() > maxRows) {
            throw new ExportRowLimitExceededException(maxRows, first.totalElements());
        }
        List<List<String>> rows = new ArrayList<>(first.rows());
        long pageCount = (first.totalElements() + PageResponse.MAX_SIZE - 1) / PageResponse.MAX_SIZE;
        for (int page = 1; page < pageCount; page++) {
            rows.addAll(request.pageReader().apply(page, PageResponse.MAX_SIZE).rows());
        }
        ExportTable table = new ExportTable(request.title(), request.headers(), rows, request.frame());
        byte[] content = request.format() == ExportFormat.PDF && request.pdfRenderer() != null
                ? request.pdfRenderer().apply(table)
                : fileWriter.write(table, request.format());
        auditTrail.record(new AuditRecord(AuditAction.LISTING_EXPORTED, request.listing(), NO_AUDITED_ENTITY, null,
                "filas=" + rows.size() + "; formato=" + request.format().extension()
                        + "; datos personales=" + (request.includesPersonalData() ? "sí" : "no"),
                request.filtersDescription()));
        String filename = request.fileBaseName() + "-" + ApplicationTime.today() + "." + request.format().extension();
        return new ExportedFile(filename, request.format().contentType(), content);
    }
}
