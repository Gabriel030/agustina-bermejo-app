package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.specialist.DiscountOfferExpirer;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ExpireDiscountOffersService implements ExpireDiscountOffersUseCase {

    private final DiscountOfferExpirer expirer;

    public ExpireDiscountOffersService(DiscountOfferExpirer expirer) {
        this.expirer = expirer;
    }

    @Override
    public int expireDiscountOffers() {
        int expired = 0;
        for (Long offerId : expirer.dueIds()) {
            if (expirer.expire(offerId)) {
                expired++;
            }
        }
        return expired;
    }
}
