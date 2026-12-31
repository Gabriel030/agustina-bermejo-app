package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.pricing.UnsettledOfferingPrice;
import com.red_escuela.backend.shared.pricing.UnsettledPriceStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record UnsettledPriceResponse(UnsettledPriceStatus status, @Schema(nullable = true) Money amount, LocalDate effectiveFrom,
                                     @Schema(nullable = true) String rejectionReason) {

    public static UnsettledPriceResponse from(UnsettledOfferingPrice price) {
        return new UnsettledPriceResponse(price.status(), price.amount(), price.effectiveFrom(), price.rejectionReason());
    }

    public UnsettledPriceResponse withoutAmount() {
        return new UnsettledPriceResponse(status, null, effectiveFrom, rejectionReason);
    }
}
