package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.domain.CampaignStatus;

import java.util.List;

public record ListCampaignsCommand(List<CampaignStatus> statuses, int page, int size) {

    public ListCampaignsCommand {
        statuses = statuses == null ? List.of() : List.copyOf(statuses);
    }
}
