package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferResponse;
import com.red_escuela.backend.crm.offer.specialist.DiscountOfferDecider;
import com.red_escuela.backend.crm.offer.specialist.DiscountOfferReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ApproveDiscountOfferService implements ApproveDiscountOfferUseCase {

    private final DiscountOfferDecider decider;
    private final DiscountOfferReader reader;

    public ApproveDiscountOfferService(DiscountOfferDecider decider, DiscountOfferReader reader) {
        this.decider = decider;
        this.reader = reader;
    }

    @Override
    public DiscountOfferResponse approveDiscountOffer(ApproveDiscountOfferCommand command) {
        decider.approve(command.offerId(), command.version());
        return reader.get(command.offerId());
    }
}
