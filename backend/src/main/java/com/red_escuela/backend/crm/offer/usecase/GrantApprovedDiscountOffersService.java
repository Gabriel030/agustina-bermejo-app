package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.specialist.DiscountOfferGranter;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GrantApprovedDiscountOffersService implements GrantApprovedDiscountOffersUseCase {

    private final DiscountOfferGranter granter;

    public GrantApprovedDiscountOffersService(DiscountOfferGranter granter) {
        this.granter = granter;
    }

    @Override
    public int grantApprovedDiscountOffers(GrantApprovedDiscountOffersCommand command) {
        return granter.grantApprovedOffersOf(command.studentPersonId(), command.programId(), command.programEnrollmentId());
    }
}
