package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.specialist.CampaignEnrollmentReservations;
import com.red_escuela.backend.identity.api.SystemBillingPersonFinder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReleaseCampaignEnrollmentReservationsService implements ReleaseCampaignEnrollmentReservationsUseCase {

    private static final String RELEASE_REASON = "La inscripción se dio de baja";

    private final CampaignEnrollmentReservations reservations;
    private final SystemBillingPersonFinder systemPersonFinder;

    public ReleaseCampaignEnrollmentReservationsService(CampaignEnrollmentReservations reservations, SystemBillingPersonFinder systemPersonFinder) {
        this.reservations = reservations;
        this.systemPersonFinder = systemPersonFinder;
    }

    @Override
    public int releaseCampaignEnrollmentReservations(Long programEnrollmentId) {
        return reservations.releaseAllOf(programEnrollmentId, RELEASE_REASON, systemPersonFinder.systemBillingPersonId());
    }
}
