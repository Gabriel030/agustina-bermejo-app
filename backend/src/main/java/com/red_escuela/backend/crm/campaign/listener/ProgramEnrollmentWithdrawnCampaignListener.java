package com.red_escuela.backend.crm.campaign.listener;

import com.red_escuela.backend.crm.campaign.usecase.ReleaseCampaignEnrollmentReservationsUseCase;
import com.red_escuela.backend.enrollment.events.ProgramEnrollmentWithdrawnEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ProgramEnrollmentWithdrawnCampaignListener {

    private final ReleaseCampaignEnrollmentReservationsUseCase releaseCampaignEnrollmentReservationsUseCase;

    public ProgramEnrollmentWithdrawnCampaignListener(ReleaseCampaignEnrollmentReservationsUseCase releaseCampaignEnrollmentReservationsUseCase) {
        this.releaseCampaignEnrollmentReservationsUseCase = releaseCampaignEnrollmentReservationsUseCase;
    }

    @EventListener
    public void onProgramEnrollmentWithdrawn(ProgramEnrollmentWithdrawnEvent event) {
        releaseCampaignEnrollmentReservationsUseCase.releaseCampaignEnrollmentReservations(event.programEnrollmentId());
    }
}
