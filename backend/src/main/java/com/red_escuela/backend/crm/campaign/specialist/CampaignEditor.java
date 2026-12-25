package com.red_escuela.backend.crm.campaign.specialist;

import com.red_escuela.backend.crm.campaign.domain.CampaignKind;
import com.red_escuela.backend.crm.campaign.domain.CampaignTerms;
import com.red_escuela.backend.crm.campaign.entity.Campaign;
import com.red_escuela.backend.crm.campaign.exception.CampaignNotFoundException;
import com.red_escuela.backend.crm.campaign.exception.CampaignScopeInvalidException;
import com.red_escuela.backend.crm.campaign.exception.CampaignStaleException;
import com.red_escuela.backend.crm.campaign.repository.CampaignRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class CampaignEditor {

    private final CampaignRepository campaignRepository;
    private final CampaignDefinitionVerifier definitionVerifier;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public CampaignEditor(CampaignRepository campaignRepository, CampaignDefinitionVerifier definitionVerifier,
                          AuditTrail auditTrail, Clock clock) {
        this.campaignRepository = campaignRepository;
        this.definitionVerifier = definitionVerifier;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public void edit(Long campaignId, CampaignTerms terms, long version) {
        Campaign campaign = campaignRepository.findLockedById(campaignId)
                .orElseThrow(() -> new CampaignNotFoundException(campaignId));
        if (!campaign.hasVersion(version)) {
            throw new CampaignStaleException(campaignId);
        }
        CampaignKind kind = definitionVerifier.kindOf(terms.discountDefinitionId());
        String before = campaign.auditSnapshot();
        campaign.edit(terms, kind, LocalDateTime.now(clock));
        try {
            campaignRepository.saveAndFlush(campaign);
        } catch (DataIntegrityViolationException invalidScope) {
            throw new CampaignScopeInvalidException();
        }
        auditTrail.record(new AuditRecord(AuditAction.CAMPAIGN_UPDATED, AuditEntityType.CAMPAIGN, campaignId, before,
                campaign.auditSnapshot(), null));
    }
}
