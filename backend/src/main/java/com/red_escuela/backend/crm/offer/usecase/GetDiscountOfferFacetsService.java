package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferFacetsResponse;
import com.red_escuela.backend.crm.offer.specialist.DiscountOfferReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetDiscountOfferFacetsService implements GetDiscountOfferFacetsUseCase {

    private final DiscountOfferReader reader;

    public GetDiscountOfferFacetsService(DiscountOfferReader reader) {
        this.reader = reader;
    }

    @Override
    public DiscountOfferFacetsResponse getDiscountOfferFacets(GetDiscountOfferFacetsCommand command) {
        return reader.facets(command.filter());
    }
}
