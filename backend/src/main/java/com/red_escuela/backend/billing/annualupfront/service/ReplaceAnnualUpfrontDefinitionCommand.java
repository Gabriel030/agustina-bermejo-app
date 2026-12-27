package com.red_escuela.backend.billing.annualupfront.service;

import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionDraft;
import org.springframework.lang.Nullable;

public record ReplaceAnnualUpfrontDefinitionCommand(Long definitionId, String closeReason, DiscountDefinitionDraft replacement, @Nullable String termsText) {
}
