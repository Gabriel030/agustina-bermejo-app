package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.shared.module.CatalogPriced;
import io.swagger.v3.oas.annotations.media.Schema;

public record OfferingPriceStatusResponse(boolean approvalRequired, @Schema(nullable = true) UnsettledPriceResponse tuition,
                                          @Schema(nullable = true) UnsettledPriceResponse enrollmentFee)
        implements CatalogPriced<OfferingPriceStatusResponse> {

    @Override
    public OfferingPriceStatusResponse withoutPrices() {
        return new OfferingPriceStatusResponse(approvalRequired,
                tuition == null ? null : tuition.withoutAmount(),
                enrollmentFee == null ? null : enrollmentFee.withoutAmount());
    }
}
