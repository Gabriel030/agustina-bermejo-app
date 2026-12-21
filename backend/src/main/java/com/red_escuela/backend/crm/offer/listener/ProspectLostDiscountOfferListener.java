package com.red_escuela.backend.crm.offer.listener;

import com.red_escuela.backend.crm.offer.usecase.CancelOpenDiscountOffersUseCase;
import com.red_escuela.backend.enrollment.events.ProspectLostEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ProspectLostDiscountOfferListener {

    private final CancelOpenDiscountOffersUseCase cancelOpenDiscountOffersUseCase;

    public ProspectLostDiscountOfferListener(CancelOpenDiscountOffersUseCase cancelOpenDiscountOffersUseCase) {
        this.cancelOpenDiscountOffersUseCase = cancelOpenDiscountOffersUseCase;
    }

    @EventListener
    public void onProspectLost(ProspectLostEvent event) {
        cancelOpenDiscountOffersUseCase.cancelOpenDiscountOffers(event.studentId());
    }
}
