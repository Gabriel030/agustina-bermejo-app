package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.dto.CampaignResponse;
import com.red_escuela.backend.crm.campaign.specialist.CampaignActivator;
import com.red_escuela.backend.crm.campaign.specialist.CampaignReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ActivateCampaignService implements ActivateCampaignUseCase {

    private final CampaignActivator activator;
    private final CampaignReader reader;

    public ActivateCampaignService(CampaignActivator activator, CampaignReader reader) {
        this.activator = activator;
        this.reader = reader;
    }

    @Override
    public CampaignResponse activateCampaign(Long campaignId) {
        activator.activate(campaignId);
        return reader.get(campaignId);
    }
}
