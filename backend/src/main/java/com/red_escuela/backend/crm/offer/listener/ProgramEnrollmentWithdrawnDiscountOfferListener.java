package com.red_escuela.backend.crm.offer.listener;

import com.red_escuela.backend.crm.offer.usecase.ReleaseEnrollmentDiscountReservationsUseCase;
import com.red_escuela.backend.enrollment.events.ProgramEnrollmentWithdrawnEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ProgramEnrollmentWithdrawnDiscountOfferListener {

    private final ReleaseEnrollmentDiscountReservationsUseCase releaseEnrollmentDiscountReservationsUseCase;

    public ProgramEnrollmentWithdrawnDiscountOfferListener(ReleaseEnrollmentDiscountReservationsUseCase releaseEnrollmentDiscountReservationsUseCase) {
        this.releaseEnrollmentDiscountReservationsUseCase = releaseEnrollmentDiscountReservationsUseCase;
    }

    @EventListener
    public void onProgramEnrollmentWithdrawn(ProgramEnrollmentWithdrawnEvent event) {
        releaseEnrollmentDiscountReservationsUseCase.releaseEnrollmentDiscountReservations(event.programEnrollmentId());
    }
}
