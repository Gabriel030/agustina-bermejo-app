package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.specialist.DiscountOfferCanceller;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CancelOpenDiscountOffersService implements CancelOpenDiscountOffersUseCase {

    private final DiscountOfferCanceller canceller;

    public CancelOpenDiscountOffersService(DiscountOfferCanceller canceller) {
        this.canceller = canceller;
    }

    @Override
    public int cancelOpenDiscountOffers(Long studentId) {
        return canceller.cancelOpenOffersOf(studentId);
    }
}
