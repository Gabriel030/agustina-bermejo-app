package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.specialist.DiscountOfferEnrollmentReservations;
import com.red_escuela.backend.identity.api.SystemBillingPersonFinder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReleaseEnrollmentDiscountReservationsService implements ReleaseEnrollmentDiscountReservationsUseCase {

    private static final String RELEASE_REASON = "La inscripción se dio de baja";

    private final DiscountOfferEnrollmentReservations enrollmentReservations;
    private final SystemBillingPersonFinder systemPersonFinder;

    public ReleaseEnrollmentDiscountReservationsService(DiscountOfferEnrollmentReservations enrollmentReservations,
                                                        SystemBillingPersonFinder systemPersonFinder) {
        this.enrollmentReservations = enrollmentReservations;
        this.systemPersonFinder = systemPersonFinder;
    }

    @Override
    public int releaseEnrollmentDiscountReservations(Long programEnrollmentId) {
        return enrollmentReservations.releaseAllOf(programEnrollmentId, RELEASE_REASON, systemPersonFinder.systemBillingPersonId());
    }
}
