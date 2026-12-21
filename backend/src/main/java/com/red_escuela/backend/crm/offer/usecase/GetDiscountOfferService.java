package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferResponse;
import com.red_escuela.backend.crm.offer.specialist.DiscountOfferReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetDiscountOfferService implements GetDiscountOfferUseCase {

    private final DiscountOfferReader reader;

    public GetDiscountOfferService(DiscountOfferReader reader) {
        this.reader = reader;
    }

    @Override
    public DiscountOfferResponse getDiscountOffer(GetDiscountOfferCommand command) {
        return reader.get(command.offerId());
    }
}
