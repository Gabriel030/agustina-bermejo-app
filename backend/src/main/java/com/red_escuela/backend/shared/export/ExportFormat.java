package com.red_escuela.backend.shared.export;

import java.util.Locale;

public enum ExportFormat {
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    PDF("pdf", "application/pdf"),
    CSV("csv", "text/csv;charset=UTF-8");

    private final String extension;
    private final String contentType;

    ExportFormat(String extension, String contentType) {
        this.extension = extension;
        this.contentType = contentType;
    }

    public String extension() {
        return extension;
    }

    public String contentType() {
        return contentType;
    }

    public static ExportFormat parse(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Formato de exportación requerido");
        }
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "xlsx" -> XLSX;
            case "pdf" -> PDF;
            default -> throw new IllegalArgumentException("Formato de exportación desconocido: " + value);
        };
    }
}
