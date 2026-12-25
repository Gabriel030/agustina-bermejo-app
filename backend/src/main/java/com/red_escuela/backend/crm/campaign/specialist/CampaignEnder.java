package com.red_escuela.backend.crm.campaign.specialist;

import com.red_escuela.backend.crm.campaign.domain.CampaignStatus;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class CampaignEnder {

    private final CampaignRepository campaignRepository;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public CampaignEnder(CampaignRepository campaignRepository, AuditTrail auditTrail, Clock clock) {
        this.campaignRepository = campaignRepository;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public void end(Long campaignId) {
        Campaign campaign = campaignRepository.findLockedById(campaignId)
                .orElseThrow(() -> new CampaignNotFoundException(campaignId));
        endAndAudit(campaign);
    }

    @Transactional(readOnly = true)
    public List<Long> dueIds() {
        return campaignRepository.findDueIds(CampaignStatus.ACTIVE, LocalDate.now(clock));
    }

    @Transactional
    public boolean endIfDue(Long campaignId) {
        Campaign campaign = campaignRepository.findLockedById(campaignId).orElseThrow();
        if (!campaign.expiredOn(LocalDate.now(clock))) {
            return false;
        }
        return endAndAudit(campaign);
    }

    private boolean endAndAudit(Campaign campaign) {
        String before = campaign.auditSnapshot();
        boolean changed = campaign.end(LocalDateTime.now(clock));
        if (!changed) {
            return false;
        }
        campaignRepository.saveAndFlush(campaign);
        auditTrail.record(new AuditRecord(AuditAction.CAMPAIGN_ENDED, AuditEntityType.CAMPAIGN, campaign.getId(), before,
                campaign.auditSnapshot(), null));
        return true;
    }
}
