package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferResponse;

public interface GetDiscountOfferUseCase {

    DiscountOfferResponse getDiscountOffer(GetDiscountOfferCommand command);
}
