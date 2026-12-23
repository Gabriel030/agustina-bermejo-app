package com.red_escuela.backend.billing.annualupfront.dto;

import com.red_escuela.backend.billing.discount.dto.DiscountDefinitionResponse;
import com.red_escuela.backend.billing.annualupfront.service.ReplacedAnnualUpfrontDefinition;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.lang.Nullable;

public record ReplacedAnnualUpfrontDefinitionResponse(DiscountDefinitionResponse closed, DiscountDefinitionResponse created,
                                                      @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) @Nullable Integer publishedTermsVersion) {

    public static ReplacedAnnualUpfrontDefinitionResponse from(ReplacedAnnualUpfrontDefinition replaced) {
        return new ReplacedAnnualUpfrontDefinitionResponse(DiscountDefinitionResponse.from(replaced.closed()), DiscountDefinitionResponse.from(replaced.created()),
                replaced.publishedTermsVersion());
    }
}
