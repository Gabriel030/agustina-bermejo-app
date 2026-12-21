package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferResponse;
import com.red_escuela.backend.crm.offer.specialist.DiscountOfferReader;
import com.red_escuela.backend.crm.offer.specialist.DiscountOfferRequester;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RequestDiscountOfferService implements RequestDiscountOfferUseCase {

    private final DiscountOfferRequester requester;
    private final DiscountOfferReader reader;

    public RequestDiscountOfferService(DiscountOfferRequester requester, DiscountOfferReader reader) {
        this.requester = requester;
        this.reader = reader;
    }

    @Override
    public DiscountOfferResponse requestDiscountOffer(RequestDiscountOfferCommand command) {
        Long offerId = requester.request(command.studentId(), command.category(), command.discountDefinitionId(), command.programId(), command.courseId(), command.terms(), command.coveredInstallments());
        return reader.get(offerId);
    }
}
