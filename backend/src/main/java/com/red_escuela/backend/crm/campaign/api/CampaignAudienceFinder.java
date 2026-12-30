package com.red_escuela.backend.crm.campaign.api;

import com.red_escuela.backend.crm.campaign.domain.CampaignChannel;
import com.red_escuela.backend.crm.campaign.domain.CampaignStatus;
import com.red_escuela.backend.crm.campaign.repository.ProspectCampaignAttributionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;

@Component
@Transactional(readOnly = true)
public class CampaignAudienceFinder {

    private final ProspectCampaignAttributionRepository attributionRepository;

    public CampaignAudienceFinder(ProspectCampaignAttributionRepository attributionRepository) {
        this.attributionRepository = attributionRepository;
    }

    public Set<Long> findProspectIdsReachedBy(Long campaignId) {
        return new HashSet<>(attributionRepository.findProspectIdsByCampaignChannelAndStatusNot(
                campaignId, CampaignChannel.COMMUNICATION, CampaignStatus.ENDED));
    }
}
