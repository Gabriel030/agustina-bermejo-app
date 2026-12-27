package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferApprovalThresholdResponse;
import com.red_escuela.backend.shared.domain.Percentage;

public interface ChangeDiscountOfferApprovalThresholdUseCase {

    DiscountOfferApprovalThresholdResponse changeDiscountOfferApprovalThreshold(Percentage thresholdPercent);
}
