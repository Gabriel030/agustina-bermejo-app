package com.red_escuela.backend.shared.export;

import java.util.ArrayList;
import java.util.List;

public final class ExportFilters {

    private ExportFilters() {
    }

    public static String describe(String... labelsAndValues) {
        List<String> parts = new ArrayList<>();
        for (int index = 0; index + 1 < labelsAndValues.length; index += 2) {
            String value = labelsAndValues[index + 1];
            if (value != null && !value.isBlank()) {
                parts.add(labelsAndValues[index] + "=" + value.trim());
            }
        }
        return parts.isEmpty() ? "sin filtros" : String.join("; ", parts);
    }
}
