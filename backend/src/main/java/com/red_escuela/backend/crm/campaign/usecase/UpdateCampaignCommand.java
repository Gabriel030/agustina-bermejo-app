package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.domain.CampaignTerms;

public record UpdateCampaignCommand(Long campaignId, CampaignTerms terms, long version) {
}
