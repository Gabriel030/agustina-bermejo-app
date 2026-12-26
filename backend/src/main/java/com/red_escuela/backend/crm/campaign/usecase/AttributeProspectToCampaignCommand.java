package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.domain.CampaignChannel;

public record AttributeProspectToCampaignCommand(Long campaignId, Long prospectId, CampaignChannel channel) {
}
