package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.dto.CampaignResponse;

public interface GetCampaignUseCase {

    CampaignResponse getCampaign(Long campaignId);
}
