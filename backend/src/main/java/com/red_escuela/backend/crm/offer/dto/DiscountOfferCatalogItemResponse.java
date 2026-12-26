package com.red_escuela.backend.crm.offer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.module.DiscountOfferKind;


public record DiscountOfferCatalogItemResponse(Long discountDefinitionId, String name, @Schema(nullable = true) Percentage termsPercent, @Schema(nullable = true) Money termsAmount,
                                               @Schema(nullable = true) Long programId, @Schema(nullable = true) Long courseId, DiscountOfferKind kind) {
}
