package com.red_escuela.backend.shared.export;

import com.red_escuela.backend.shared.audit.AuditEntityType;

import java.util.List;
import java.util.function.BiFunction;

public record ListingExportRequest(AuditEntityType listing, String fileBaseName, String title, List<String> headers,
                                   ExportFormat format, boolean includesPersonalData, String filtersDescription,
                                   BiFunction<Integer, Integer, ExportPage> pageReader) {
}
