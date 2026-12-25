package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.dto.CampaignResponse;
import com.red_escuela.backend.crm.campaign.specialist.CampaignCreator;
import com.red_escuela.backend.crm.campaign.specialist.CampaignReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateCampaignService implements CreateCampaignUseCase {

    private final CampaignCreator creator;
    private final CampaignReader reader;

    public CreateCampaignService(CampaignCreator creator, CampaignReader reader) {
        this.creator = creator;
        this.reader = reader;
    }

    @Override
    public CampaignResponse createCampaign(CreateCampaignCommand command) {
        Long campaignId = creator.create(command.terms());
        return reader.get(campaignId);
    }
}
