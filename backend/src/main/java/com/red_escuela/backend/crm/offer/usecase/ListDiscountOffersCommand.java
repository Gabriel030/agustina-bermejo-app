package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.domain.DiscountOfferFilter;
import com.red_escuela.backend.crm.offer.domain.DiscountOfferSort;

public record ListDiscountOffersCommand(DiscountOfferFilter filter, DiscountOfferSort sort, int page, int size) {
}
