package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferResponse;
import com.red_escuela.backend.crm.offer.specialist.DiscountOfferReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListDiscountOffersService implements ListDiscountOffersUseCase {

    private final DiscountOfferReader reader;

    public ListDiscountOffersService(DiscountOfferReader reader) {
        this.reader = reader;
    }

    @Override
    public PageResponse<DiscountOfferResponse> listDiscountOffers(ListDiscountOffersCommand command) {
        return reader.list(command.filter(), command.sort(), command.page(), command.size());
    }
}
