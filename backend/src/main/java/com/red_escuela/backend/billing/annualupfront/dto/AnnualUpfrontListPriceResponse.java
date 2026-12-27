package com.red_escuela.backend.billing.annualupfront.dto;

import com.red_escuela.backend.billing.annualupfront.service.AnnualUpfrontListPrice;
import com.red_escuela.backend.shared.domain.Money;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

public record AnnualUpfrontListPriceResponse(LocalDate effectiveOn, int installmentCount,
                                             @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Cuota de lista vigente; null si la carrera no tiene precio de cuota") Money listAmount,
                                             @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, description = "Cuota con el descuento de marketing aplicado; null si no hay precio") Money finalAmount) {

    public static AnnualUpfrontListPriceResponse from(AnnualUpfrontListPrice price) {
        return new AnnualUpfrontListPriceResponse(price.effectiveOn(), price.installmentCount(), price.listAmount(), price.finalAmount());
    }
}
