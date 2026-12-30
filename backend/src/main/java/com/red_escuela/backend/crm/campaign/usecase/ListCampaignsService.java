package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.dto.CampaignResponse;
import com.red_escuela.backend.crm.campaign.specialist.CampaignReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class ListCampaignsService implements ListCampaignsUseCase {

    private final CampaignReader reader;

    public ListCampaignsService(CampaignReader reader) {
        this.reader = reader;
    }

    @Override
    public PageResponse<CampaignResponse> listCampaigns(ListCampaignsCommand command) {
        return reader.list(command.statuses(), command.page(), command.size());
    }
}
