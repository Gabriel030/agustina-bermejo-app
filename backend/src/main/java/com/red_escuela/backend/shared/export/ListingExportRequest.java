package com.red_escuela.backend.shared.export;

import com.red_escuela.backend.shared.audit.AuditEntityType;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

public record ListingExportRequest(AuditEntityType listing, String fileBaseName, String title, List<String> headers,
                                   ExportFormat format, boolean includesPersonalData, String filtersDescription,
                                   BiFunction<Integer, Integer, ExportPage> pageReader, ExportFrame frame,
                                   Function<ExportTable, byte[]> pdfRenderer) {

    public ListingExportRequest(AuditEntityType listing, String fileBaseName, String title, List<String> headers,
                                ExportFormat format, boolean includesPersonalData, String filtersDescription,
                                BiFunction<Integer, Integer, ExportPage> pageReader, ExportFrame frame) {
        this(listing, fileBaseName, title, headers, format, includesPersonalData, filtersDescription, pageReader, frame, null);
    }

    public ListingExportRequest(AuditEntityType listing, String fileBaseName, String title, List<String> headers,
                                ExportFormat format, boolean includesPersonalData, String filtersDescription,
                                BiFunction<Integer, Integer, ExportPage> pageReader) {
        this(listing, fileBaseName, title, headers, format, includesPersonalData, filtersDescription, pageReader, null, null);
    }
}
