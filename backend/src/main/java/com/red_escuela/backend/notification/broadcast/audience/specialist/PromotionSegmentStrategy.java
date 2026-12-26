package com.red_escuela.backend.notification.broadcast.audience.specialist;

import com.red_escuela.backend.crm.campaign.api.CampaignAudienceFinder;
import com.red_escuela.backend.identity.api.PersonAudienceFinder;
import com.red_escuela.backend.notification.broadcast.audience.domain.SegmentKey;
import com.red_escuela.backend.notification.broadcast.audience.exception.InvalidSegmentCriterionException;
import com.red_escuela.backend.platform.api.FeatureQuery;
import com.red_escuela.backend.platform.model.FeatureCode;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

@Component
public class PromotionSegmentStrategy implements SegmentStrategy {

    private final CampaignAudienceFinder campaignAudienceFinder;
    private final PersonAudienceFinder personAudienceFinder;
    private final FeatureQuery featureQuery;

    public PromotionSegmentStrategy(CampaignAudienceFinder campaignAudienceFinder, PersonAudienceFinder personAudienceFinder, FeatureQuery featureQuery) {
        this.campaignAudienceFinder = campaignAudienceFinder;
        this.personAudienceFinder = personAudienceFinder;
        this.featureQuery = featureQuery;
    }

    @Override
    public SegmentKey key() {
        return SegmentKey.CAMPAIGN;
    }

    @Override
    public List<String> parameterNames() {
        return List.of("campaignId");
    }

    @Override
    public boolean isAvailable() {
        return featureQuery.isEnabled(FeatureCode.CRM);
    }

    @Override
    public Set<Long> resolvePersonIds(String value) {
        Set<Long> prospectIds = campaignAudienceFinder.findProspectIdsReachedBy(parseId(value));
        return personAudienceFinder.personIdsOfStudents(prospectIds);
    }

    private Long parseId(String value) {
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException | NullPointerException e) {
            throw new InvalidSegmentCriterionException(SegmentKey.CAMPAIGN);
        }
    }
}
