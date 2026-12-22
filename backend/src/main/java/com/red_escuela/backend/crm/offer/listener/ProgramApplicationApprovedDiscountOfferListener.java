package com.red_escuela.backend.crm.offer.listener;

import com.red_escuela.backend.crm.offer.usecase.GrantApprovedDiscountOffersCommand;
import com.red_escuela.backend.crm.offer.usecase.GrantApprovedDiscountOffersUseCase;
import com.red_escuela.backend.enrollment.events.ProgramApplicationApprovedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ProgramApplicationApprovedDiscountOfferListener {

    private final GrantApprovedDiscountOffersUseCase grantApprovedDiscountOffersUseCase;

    public ProgramApplicationApprovedDiscountOfferListener(GrantApprovedDiscountOffersUseCase grantApprovedDiscountOffersUseCase) {
        this.grantApprovedDiscountOffersUseCase = grantApprovedDiscountOffersUseCase;
    }

    @EventListener
    public void onProgramApplicationApproved(ProgramApplicationApprovedEvent event) {
        if (event.programEnrollmentId() == null) {
            return;
        }
        grantApprovedDiscountOffersUseCase.grantApprovedDiscountOffers(new GrantApprovedDiscountOffersCommand(event.studentPersonId(),
                event.programId(), event.programEnrollmentId()));
    }
}
