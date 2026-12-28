package com.red_escuela.backend.crm.campaign.specialist;

import com.red_escuela.backend.crm.campaign.domain.CampaignKind;
import com.red_escuela.backend.crm.campaign.domain.CampaignTerms;
import com.red_escuela.backend.crm.campaign.entity.Campaign;
import com.red_escuela.backend.crm.campaign.exception.CampaignScopeInvalidException;
import com.red_escuela.backend.crm.campaign.repository.CampaignRepository;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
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
public class CampaignCreator {

    private final CampaignRepository campaignRepository;
    private final CampaignDefinitionVerifier definitionVerifier;
    private final CurrentPersonService currentPersonService;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public CampaignCreator(CampaignRepository campaignRepository, CampaignDefinitionVerifier definitionVerifier,
                           CurrentPersonService currentPersonService, AuditTrail auditTrail, Clock clock) {
        this.campaignRepository = campaignRepository;
        this.definitionVerifier = definitionVerifier;
        this.currentPersonService = currentPersonService;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public Long create(CampaignTerms terms) {
        CampaignKind kind = definitionVerifier.kindOf(terms.discountDefinitionId());
        Long personId = currentPersonService.resolveCurrentPerson().getId();
        Campaign campaign = Campaign.draft(terms, kind, personId, LocalDateTime.now(clock));
        try {
            campaignRepository.saveAndFlush(campaign);
        } catch (DataIntegrityViolationException invalidScope) {
            throw new CampaignScopeInvalidException();
        }
        auditTrail.record(new AuditRecord(AuditAction.CAMPAIGN_CREATED, AuditEntityType.CAMPAIGN, campaign.getId(), null,
                campaign.auditSnapshot(), null));
        return campaign.getId();
    }
}
