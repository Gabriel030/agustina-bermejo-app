package com.red_escuela.backend.crm.campaign.repository;

import com.red_escuela.backend.crm.campaign.domain.CampaignStatus;
import com.red_escuela.backend.crm.campaign.entity.Campaign;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Campaign c where c.id = :id")
    Optional<Campaign> findLockedById(@Param("id") Long id);

    Page<Campaign> findByStatusIn(Collection<CampaignStatus> statuses, Pageable pageable);

    @Query("select c from Campaign c where c.status = :status and c.id in (select a.campaignId from ProspectCampaignAttribution a where a.prospectId = :prospectId) order by c.id")
    List<Campaign> findByStatusAttributedTo(@Param("status") CampaignStatus status, @Param("prospectId") Long prospectId);

    List<Campaign> findByStatusAndProgramIdInOrderById(CampaignStatus status, Collection<Long> programIds);

    List<Campaign> findByStatusAndProgramIdOrderById(CampaignStatus status, Long programId);

    @Query("select c.id from Campaign c where c.status = :status and c.validTo < :today order by c.id")
    List<Long> findDueIds(@Param("status") CampaignStatus status, @Param("today") LocalDate today);
}
