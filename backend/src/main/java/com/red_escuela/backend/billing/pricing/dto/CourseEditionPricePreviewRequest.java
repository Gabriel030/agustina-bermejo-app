package com.red_escuela.backend.billing.pricing.dto;

import com.red_escuela.backend.billing.pricing.domain.CourseEditionPriceAdjustment;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.domain.Percentage;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;

public record CourseEditionPricePreviewRequest(@Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) NonNegativeMoney amount,
                                               @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Percentage increasePercent) {

    @JsonIgnore
    @AssertTrue(message = "Indicá un valor nuevo o un porcentaje, no ambos.")
    public boolean isAtMostOneAdjustment() {
        return amount == null || increasePercent == null;
    }

    public CourseEditionPriceAdjustment adjustmentOrNull() {
        return amount == null && increasePercent == null ? null : new CourseEditionPriceAdjustment(amount, increasePercent);
    }
}
