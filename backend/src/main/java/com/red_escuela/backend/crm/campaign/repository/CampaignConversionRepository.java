package com.red_escuela.backend.crm.campaign.repository;

import com.red_escuela.backend.crm.campaign.entity.CampaignConversion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CampaignConversionRepository extends JpaRepository<CampaignConversion, Long> {

    boolean existsByProspectIdAndCampaignId(Long prospectId, Long campaignId);

    long countByCampaignId(Long campaignId);

    @Query("select c.campaignId as campaignId, count(c) as total from CampaignConversion c where c.campaignId in :campaignIds group by c.campaignId")
    List<CampaignTotal> countByCampaignIds(@Param("campaignIds") Collection<Long> campaignIds);
}
