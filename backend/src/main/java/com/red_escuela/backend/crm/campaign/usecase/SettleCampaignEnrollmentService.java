package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.specialist.CampaignEnrollmentSettler;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class SettleCampaignEnrollmentService implements SettleCampaignEnrollmentUseCase {

    private final CampaignEnrollmentSettler settler;

    public SettleCampaignEnrollmentService(CampaignEnrollmentSettler settler) {
        this.settler = settler;
    }

    @Override
    public int settleCampaignEnrollment(SettleCampaignEnrollmentCommand command) {
        return settler.settle(command.studentPersonId(), command.programId(), command.programEnrollmentId());
    }
}
