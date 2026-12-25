package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.dto.CampaignResponse;
import com.red_escuela.backend.crm.campaign.specialist.CampaignReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetCampaignService implements GetCampaignUseCase {

    private final CampaignReader reader;

    public GetCampaignService(CampaignReader reader) {
        this.reader = reader;
    }

    @Override
    public CampaignResponse getCampaign(Long campaignId) {
        return reader.get(campaignId);
    }
}
