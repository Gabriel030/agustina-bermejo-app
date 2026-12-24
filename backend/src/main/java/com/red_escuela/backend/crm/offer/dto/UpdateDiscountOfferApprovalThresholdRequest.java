package com.red_escuela.backend.crm.offer.dto;

import com.red_escuela.backend.shared.domain.Percentage;
import jakarta.validation.constraints.NotNull;

public record UpdateDiscountOfferApprovalThresholdRequest(@NotNull Percentage thresholdPercent) {
}
