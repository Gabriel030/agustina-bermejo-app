package com.red_escuela.backend.billing.pricing.dto;

import com.red_escuela.backend.billing.pricing.domain.CourseEditionPriceAdjustment;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.domain.Percentage;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record CourseEditionPriceChangeRequest(@NotEmpty List<@NotNull Long> editionIds,
                                              @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) NonNegativeMoney amount,
                                              @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Percentage increasePercent,
                                              @NotBlank String changeReason) {

    @JsonIgnore
    @AssertTrue(message = "Indicá un valor nuevo o un porcentaje, uno solo.")
    public boolean isExactlyOneAdjustment() {
        return (amount == null) != (increasePercent == null);
    }

    public CourseEditionPriceAdjustment adjustment() {
        return new CourseEditionPriceAdjustment(amount, increasePercent);
    }
}
