package com.red_escuela.backend.crm.campaign.repository;

import com.red_escuela.backend.crm.campaign.entity.CampaignEnrollmentReservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CampaignEnrollmentReservationRepository extends JpaRepository<CampaignEnrollmentReservation, Long> {

    boolean existsByCampaignIdAndProgramEnrollmentIdAndReleasedAtIsNull(Long campaignId, Long programEnrollmentId);

    List<CampaignEnrollmentReservation> findByProgramEnrollmentIdAndReleasedAtIsNullOrderById(Long programEnrollmentId);
}
