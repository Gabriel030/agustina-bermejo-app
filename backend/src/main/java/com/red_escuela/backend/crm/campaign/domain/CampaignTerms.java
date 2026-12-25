package com.red_escuela.backend.crm.campaign.domain;

import com.red_escuela.backend.crm.campaign.exception.CampaignPeriodInvalidException;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;

public record CampaignTerms(String name, Long discountDefinitionId, Long programId, Long programCohortId, LocalDate validFrom,
                            LocalDate validTo, Set<CampaignChannel> channels) {

    public CampaignTerms {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(discountDefinitionId, "discountDefinitionId");
        Objects.requireNonNull(programId, "programId");
        Objects.requireNonNull(validFrom, "validFrom");
        Objects.requireNonNull(validTo, "validTo");
        Objects.requireNonNull(channels, "channels");
        if (validTo.isBefore(validFrom)) {
            throw new CampaignPeriodInvalidException();
        }
        channels = Set.copyOf(channels);
    }
}
