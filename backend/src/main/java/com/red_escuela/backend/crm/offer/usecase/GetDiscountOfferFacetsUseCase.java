package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferFacetsResponse;

public interface GetDiscountOfferFacetsUseCase {

    DiscountOfferFacetsResponse getDiscountOfferFacets(GetDiscountOfferFacetsCommand command);
}
