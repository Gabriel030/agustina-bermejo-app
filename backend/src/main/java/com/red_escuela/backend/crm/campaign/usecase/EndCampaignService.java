package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.dto.CampaignResponse;
import com.red_escuela.backend.crm.campaign.specialist.CampaignEnder;
import com.red_escuela.backend.crm.campaign.specialist.CampaignReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class EndCampaignService implements EndCampaignUseCase {

    private final CampaignEnder ender;
    private final CampaignReader reader;

    public EndCampaignService(CampaignEnder ender, CampaignReader reader) {
        this.ender = ender;
        this.reader = reader;
    }

    @Override
    public CampaignResponse endCampaign(Long campaignId) {
        ender.end(campaignId);
        return reader.get(campaignId);
    }
}
