package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferCatalogItemResponse;
import com.red_escuela.backend.crm.offer.specialist.DiscountOfferReader;
import com.red_escuela.backend.shared.UseCase;
import java.util.List;

@UseCase
public class ListDiscountOfferCatalogService implements ListDiscountOfferCatalogUseCase {

    private final DiscountOfferReader reader;

    public ListDiscountOfferCatalogService(DiscountOfferReader reader) {
        this.reader = reader;
    }

    @Override
    public List<DiscountOfferCatalogItemResponse> listDiscountOfferCatalog(ListDiscountOfferCatalogCommand command) {
        return reader.catalog(command.category());
    }
}
