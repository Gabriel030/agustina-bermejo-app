package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.dto.CampaignAttributionResponse;

public interface AttributeProspectToCampaignUseCase {

    CampaignAttributionResponse attributeProspectToCampaign(AttributeProspectToCampaignCommand command);
}
