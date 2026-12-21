package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListDiscountOffersUseCase {

    PageResponse<DiscountOfferResponse> listDiscountOffers(ListDiscountOffersCommand command);
}
