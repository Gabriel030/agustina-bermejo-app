package com.red_escuela.backend.shared.export;

import java.util.List;

public record ExportTable(String title, List<String> headers, List<List<String>> rows, ExportFrame frame) {

    public ExportTable(String title, List<String> headers, List<List<String>> rows) {
        this(title, headers, rows, null);
    }
}
