package com.red_escuela.backend.crm.campaign.repository;

import com.red_escuela.backend.crm.campaign.domain.CampaignChannel;
import com.red_escuela.backend.crm.campaign.domain.CampaignStatus;
import com.red_escuela.backend.crm.campaign.entity.ProspectCampaignAttribution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProspectCampaignAttributionRepository extends JpaRepository<ProspectCampaignAttribution, Long> {

    Optional<ProspectCampaignAttribution> findByProspectIdAndCampaignId(Long prospectId, Long campaignId);

    long countByCampaignId(Long campaignId);

    @Query("select a.campaignId as campaignId, count(a) as total from ProspectCampaignAttribution a where a.campaignId in :campaignIds group by a.campaignId")
    List<CampaignTotal> countByCampaignIds(@Param("campaignIds") Collection<Long> campaignIds);

    @Query("select a.prospectId from ProspectCampaignAttribution a where a.campaignId = :campaignId and a.channel = :channel "
            + "and a.campaignId in (select c.id from Campaign c where c.status <> :excludedStatus)")
    List<Long> findProspectIdsByCampaignChannelAndStatusNot(@Param("campaignId") Long campaignId, @Param("channel") CampaignChannel channel,
                                                            @Param("excludedStatus") CampaignStatus excludedStatus);
}
