package com.red_escuela.backend.crm.offer.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;
import jakarta.validation.Valid;

public record DiscountOfferTermsRequest(@Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Percentage percent, @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Valid Money amount) {
}
