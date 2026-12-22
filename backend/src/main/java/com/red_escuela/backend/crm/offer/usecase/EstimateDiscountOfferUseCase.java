package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferEstimateResponse;

public interface EstimateDiscountOfferUseCase {

    DiscountOfferEstimateResponse estimateDiscountOffer(EstimateDiscountOfferCommand command);
}
