package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.dto.CampaignAttributionResponse;
import com.red_escuela.backend.crm.campaign.specialist.CampaignAttributor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class AttributeProspectToCampaignService implements AttributeProspectToCampaignUseCase {

    private final CampaignAttributor attributor;

    public AttributeProspectToCampaignService(CampaignAttributor attributor) {
        this.attributor = attributor;
    }

    @Override
    public CampaignAttributionResponse attributeProspectToCampaign(AttributeProspectToCampaignCommand command) {
        return attributor.attribute(command.campaignId(), command.prospectId(), command.channel());
    }
}
