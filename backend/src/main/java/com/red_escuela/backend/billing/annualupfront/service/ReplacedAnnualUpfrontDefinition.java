package com.red_escuela.backend.billing.annualupfront.service;

import com.red_escuela.backend.billing.discount.domain.DiscountDefinition;
import org.springframework.lang.Nullable;

public record ReplacedAnnualUpfrontDefinition(DiscountDefinition closed, DiscountDefinition created, @Nullable Integer publishedTermsVersion) {
}
