package com.red_escuela.backend.reports.dto;

import com.red_escuela.backend.reports.domain.ReportCategory;
import com.red_escuela.backend.reports.domain.ReportType;

import java.util.Arrays;
import java.util.List;

public record ReportCatalogResponse(List<Category> categories) {

    public record Category(ReportCategory category, String label, List<Entry> reports) {
    }

    public record Entry(ReportType type, String label, boolean available) {
    }

    public static ReportCatalogResponse current() {
        return new ReportCatalogResponse(Arrays.stream(ReportCategory.values())
                .map(category -> new Category(category, category.label(), ReportType.ofCategory(category).stream()
                        .map(type -> new Entry(type, type.label(), type.available()))
                        .toList()))
                .toList());
    }
}
