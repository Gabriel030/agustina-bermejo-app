package com.red_escuela.backend.crm.campaign.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.crm.campaign.domain.CampaignChannel;
import com.red_escuela.backend.crm.campaign.domain.CampaignTerms;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Set;

public record UpdateCampaignRequest(
        @NotBlank @Size(max = 200) String name,
        @NotNull Long discountDefinitionId,
        @NotNull Long programId,
        @Schema(nullable = true) Long programCohortId,
        @NotNull LocalDate validFrom,
        @NotNull LocalDate validTo,
        @NotNull Set<CampaignChannel> channels,
        @NotNull Long version) {

    public CampaignTerms toTerms() {
        return new CampaignTerms(name, discountDefinitionId, programId, programCohortId, validFrom, validTo, channels);
    }
}
