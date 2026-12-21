package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferResponse;
import com.red_escuela.backend.crm.offer.specialist.DiscountOfferDecider;
import com.red_escuela.backend.crm.offer.specialist.DiscountOfferReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ApproveDiscountOfferExceptionService implements ApproveDiscountOfferExceptionUseCase {

    private final DiscountOfferDecider decider;
    private final DiscountOfferReader reader;

    public ApproveDiscountOfferExceptionService(DiscountOfferDecider decider, DiscountOfferReader reader) {
        this.decider = decider;
        this.reader = reader;
    }

    @Override
    public DiscountOfferResponse approveDiscountOfferException(ApproveDiscountOfferExceptionCommand command) {
        decider.approveException(command.offerId(), command.version(), command.reason());
        return reader.get(command.offerId());
    }
}
