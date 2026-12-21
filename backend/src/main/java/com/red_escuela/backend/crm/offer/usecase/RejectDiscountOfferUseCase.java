package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferResponse;

public interface RejectDiscountOfferUseCase {

    DiscountOfferResponse rejectDiscountOffer(RejectDiscountOfferCommand command);
}
