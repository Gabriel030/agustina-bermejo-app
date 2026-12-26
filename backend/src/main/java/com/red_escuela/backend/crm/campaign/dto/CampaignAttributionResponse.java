package com.red_escuela.backend.crm.campaign.dto;

import com.red_escuela.backend.crm.campaign.domain.CampaignChannel;
import com.red_escuela.backend.crm.campaign.entity.ProspectCampaignAttribution;

import java.time.LocalDateTime;

public record CampaignAttributionResponse(Long campaignId, Long prospectId, CampaignChannel channel, LocalDateTime attributedAt) {

    public static CampaignAttributionResponse of(ProspectCampaignAttribution attribution) {
        return new CampaignAttributionResponse(attribution.getCampaignId(), attribution.getProspectId(), attribution.getChannel(),
                attribution.getAttributedAt());
    }
}
