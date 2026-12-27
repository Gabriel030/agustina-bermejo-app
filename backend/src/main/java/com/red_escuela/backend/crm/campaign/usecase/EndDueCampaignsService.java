package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.specialist.CampaignEnder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class EndDueCampaignsService implements EndDueCampaignsUseCase {

    private final CampaignEnder ender;

    public EndDueCampaignsService(CampaignEnder ender) {
        this.ender = ender;
    }

    @Override
    public int endDueCampaigns() {
        int ended = 0;
        for (Long campaignId : ender.dueIds()) {
            if (ender.endIfDue(campaignId)) {
                ended++;
            }
        }
        return ended;
    }
}
