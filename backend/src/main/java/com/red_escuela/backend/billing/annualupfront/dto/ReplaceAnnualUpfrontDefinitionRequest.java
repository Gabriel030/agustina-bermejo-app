package com.red_escuela.backend.billing.annualupfront.dto;

import com.red_escuela.backend.billing.discount.dto.CreateDiscountDefinitionRequest;
import com.red_escuela.backend.billing.annualupfront.service.ReplaceAnnualUpfrontDefinitionCommand;
import com.red_escuela.backend.billing.annualupfront.domain.AnnualUpfrontTermsVersion;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.lang.Nullable;

public record ReplaceAnnualUpfrontDefinitionRequest(@NotBlank String closeReason, @NotNull @Valid CreateDiscountDefinitionRequest replacement,
                                                    @Schema(description = "Si viene, se publica una versión nueva de los términos en la misma operación") @Nullable @Size(min = AnnualUpfrontTermsVersion.MIN_TEXT_LENGTH, max = AnnualUpfrontTermsVersion.MAX_TEXT_LENGTH) String termsText) {

    public ReplaceAnnualUpfrontDefinitionCommand toCommand(Long definitionId) {
        return new ReplaceAnnualUpfrontDefinitionCommand(definitionId, closeReason, replacement.toDraft(), termsText);
    }
}
