package com.red_escuela.backend.crm.campaign.entity;

import com.red_escuela.backend.crm.campaign.domain.CampaignChannel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "prospect_campaign_attribution")
@Getter
@NoArgsConstructor
public class ProspectCampaignAttribution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "prospect_id", nullable = false)
    private Long prospectId;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 30)
    private CampaignChannel channel;

    @Column(name = "attributed_at", nullable = false)
    private LocalDateTime attributedAt;

    @Column(name = "attributed_by_person_id", nullable = false)
    private Long attributedByPersonId;

    public static ProspectCampaignAttribution of(Long prospectId, Long campaignId, CampaignChannel channel, Long attributedByPersonId,
                                                 LocalDateTime now) {
        ProspectCampaignAttribution attribution = new ProspectCampaignAttribution();
        attribution.prospectId = prospectId;
        attribution.campaignId = campaignId;
        attribution.channel = channel;
        attribution.attributedByPersonId = attributedByPersonId;
        attribution.attributedAt = now;
        return attribution;
    }

    public String auditSnapshot() {
        return "prospect=" + prospectId + ", channel=" + channel;
    }
}
