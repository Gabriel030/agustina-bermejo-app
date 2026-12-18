package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.shared.module.CatalogPriced;

import java.util.List;

public record ProgramEnrollmentApplicationPage(List<ProgramEnrollmentApplicationResponse> items, long totalElements)
        implements CatalogPriced<ProgramEnrollmentApplicationPage> {

    @Override
    public ProgramEnrollmentApplicationPage withoutPrices() {
        return new ProgramEnrollmentApplicationPage(items.stream().map(ProgramEnrollmentApplicationResponse::withoutPrices).toList(), totalElements);
    }
}
