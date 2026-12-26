package com.red_escuela.backend.crm.campaign.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.crm.campaign.domain.CampaignChannel;
import com.red_escuela.backend.crm.campaign.domain.CampaignKind;
import com.red_escuela.backend.crm.campaign.domain.CampaignMetrics;
import com.red_escuela.backend.crm.campaign.domain.CampaignStatus;
import com.red_escuela.backend.crm.campaign.entity.Campaign;
import com.red_escuela.backend.shared.domain.Percentage;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

public record CampaignResponse(
        Long id,
        String name,
        Long discountDefinitionId,
        CampaignKind kind,
        Long programId,
        @Schema(nullable = true) Long programCohortId,
        LocalDate validFrom,
        LocalDate validTo,
        CampaignStatus status,
        List<CampaignChannel> channels,
        long version,
        Long createdByPersonId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        long reachedCount,
        long enrolledCount,
        @Schema(nullable = true) Percentage conversionPercent) {

    public static CampaignResponse of(Campaign campaign, CampaignMetrics metrics) {
        List<CampaignChannel> channels = campaign.getChannels().stream().sorted(Comparator.naturalOrder()).toList();
        return new CampaignResponse(campaign.getId(), campaign.getName(), campaign.getDiscountDefinitionId(), campaign.getKind(),
                campaign.getProgramId(), campaign.getProgramCohortId(), campaign.getValidFrom(), campaign.getValidTo(),
                campaign.getStatus(), channels, campaign.getVersion(), campaign.getCreatedByPersonId(), campaign.getCreatedAt(),
                campaign.getUpdatedAt(), metrics.reached(), metrics.enrolled(), metrics.conversion().orElse(null));
    }
}
