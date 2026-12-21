package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferCatalogItemResponse;
import java.util.List;

public interface ListDiscountOfferCatalogUseCase {

    List<DiscountOfferCatalogItemResponse> listDiscountOfferCatalog(ListDiscountOfferCatalogCommand command);
}
