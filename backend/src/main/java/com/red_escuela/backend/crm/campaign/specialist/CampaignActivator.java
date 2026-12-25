package com.red_escuela.backend.crm.campaign.specialist;

import com.red_escuela.backend.crm.campaign.entity.Campaign;
import com.red_escuela.backend.crm.campaign.exception.CampaignNotFoundException;
import com.red_escuela.backend.crm.campaign.repository.CampaignRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class CampaignActivator {

    private final CampaignRepository campaignRepository;
    private final CampaignDefinitionVerifier definitionVerifier;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public CampaignActivator(CampaignRepository campaignRepository, CampaignDefinitionVerifier definitionVerifier,
                             AuditTrail auditTrail, Clock clock) {
        this.campaignRepository = campaignRepository;
        this.definitionVerifier = definitionVerifier;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public void activate(Long campaignId) {
        Campaign campaign = campaignRepository.findLockedById(campaignId)
                .orElseThrow(() -> new CampaignNotFoundException(campaignId));
        String before = campaign.auditSnapshot();
        boolean alreadyActive = !campaign.activate(LocalDateTime.now(clock));
        if (alreadyActive) {
            return;
        }
        definitionVerifier.verifyActivatable(campaign);
        campaignRepository.saveAndFlush(campaign);
        auditTrail.record(new AuditRecord(AuditAction.CAMPAIGN_ACTIVATED, AuditEntityType.CAMPAIGN, campaignId, before,
                campaign.auditSnapshot(), null));
    }
}
