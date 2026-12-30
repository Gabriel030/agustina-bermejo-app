package com.red_escuela.backend.crm.campaign.domain;

import com.red_escuela.backend.shared.domain.Percentage;

import java.util.Optional;

public record CampaignMetrics(long reached, long enrolled) {

    public static CampaignMetrics none() {
        return new CampaignMetrics(0, 0);
    }

    public Optional<Percentage> conversion() {
        return Percentage.ratio(enrolled, reached);
    }
}
