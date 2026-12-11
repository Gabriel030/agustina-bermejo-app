package com.red_escuela.backend.shared.export;

import java.util.List;

public record ExportPage(List<List<String>> rows, long totalElements) {
}
