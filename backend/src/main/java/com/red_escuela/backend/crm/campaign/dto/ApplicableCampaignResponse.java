package com.red_escuela.backend.crm.campaign.dto;

import com.red_escuela.backend.crm.campaign.domain.CampaignKind;
import com.red_escuela.backend.crm.campaign.entity.Campaign;
import com.red_escuela.backend.shared.domain.Money;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.Optional;

public record ApplicableCampaignResponse(
        Long id,
        String name,
        CampaignKind kind,
        Long programId,
        @Schema(nullable = true) Long programCohortId,
        LocalDate validFrom,
        LocalDate validTo,
        @Schema(nullable = true) Money estimatedAnnualBenefit) {

    public static ApplicableCampaignResponse of(Campaign campaign, Optional<Money> estimatedAnnualBenefit) {
        return new ApplicableCampaignResponse(campaign.getId(), campaign.getName(), campaign.getKind(), campaign.getProgramId(),
                campaign.getProgramCohortId(), campaign.getValidFrom(), campaign.getValidTo(), estimatedAnnualBenefit.orElse(null));
    }
}
