package com.red_escuela.backend.crm.campaign.listener;

import com.red_escuela.backend.crm.campaign.usecase.SettleCampaignEnrollmentCommand;
import com.red_escuela.backend.crm.campaign.usecase.SettleCampaignEnrollmentUseCase;
import com.red_escuela.backend.enrollment.events.ProgramApplicationApprovedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ProgramApplicationApprovedCampaignListener {

    private final SettleCampaignEnrollmentUseCase settleCampaignEnrollmentUseCase;

    public ProgramApplicationApprovedCampaignListener(SettleCampaignEnrollmentUseCase settleCampaignEnrollmentUseCase) {
        this.settleCampaignEnrollmentUseCase = settleCampaignEnrollmentUseCase;
    }

    @EventListener
    public void onProgramApplicationApproved(ProgramApplicationApprovedEvent event) {
        if (event.programEnrollmentId() == null) {
            return;
        }
        settleCampaignEnrollmentUseCase.settleCampaignEnrollment(new SettleCampaignEnrollmentCommand(event.studentPersonId(), event.programId(),
                event.programEnrollmentId()));
    }
}
