package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.dto.CampaignResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListCampaignsUseCase {

    PageResponse<CampaignResponse> listCampaigns(ListCampaignsCommand command);
}
