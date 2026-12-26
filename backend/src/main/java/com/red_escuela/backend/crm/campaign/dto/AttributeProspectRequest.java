package com.red_escuela.backend.crm.campaign.dto;

import com.red_escuela.backend.crm.campaign.domain.CampaignChannel;
import jakarta.validation.constraints.NotNull;

public record AttributeProspectRequest(@NotNull Long prospectId, @NotNull CampaignChannel channel) {
}
