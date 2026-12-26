package com.red_escuela.backend.crm.campaign.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "campaign_conversion")
@Getter
@NoArgsConstructor
public class CampaignConversion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "prospect_id", nullable = false)
    private Long prospectId;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    @Column(name = "program_enrollment_id", nullable = false)
    private Long programEnrollmentId;

    @Column(name = "converted_at", nullable = false)
    private LocalDateTime convertedAt;

    public static CampaignConversion of(Long prospectId, Long campaignId, Long programEnrollmentId, LocalDateTime now) {
        CampaignConversion conversion = new CampaignConversion();
        conversion.prospectId = prospectId;
        conversion.campaignId = campaignId;
        conversion.programEnrollmentId = programEnrollmentId;
        conversion.convertedAt = now;
        return conversion;
    }
}
