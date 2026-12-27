package com.red_escuela.backend.crm.campaign.specialist;

import com.red_escuela.backend.crm.campaign.domain.CampaignChannel;
import com.red_escuela.backend.crm.campaign.dto.CampaignAttributionResponse;
import com.red_escuela.backend.crm.campaign.entity.Campaign;
import com.red_escuela.backend.crm.campaign.entity.ProspectCampaignAttribution;
import com.red_escuela.backend.crm.campaign.exception.CampaignNotAttributableException;
import com.red_escuela.backend.crm.campaign.exception.CampaignNotFoundException;
import com.red_escuela.backend.crm.campaign.repository.CampaignRepository;
import com.red_escuela.backend.crm.campaign.repository.ProspectCampaignAttributionRepository;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

@Component
public class CampaignAttributor {

    private final CampaignRepository campaignRepository;
    private final ProspectCampaignAttributionRepository attributionRepository;
    private final StudentFinder studentFinder;
    private final CurrentPersonService currentPersonService;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public CampaignAttributor(CampaignRepository campaignRepository, ProspectCampaignAttributionRepository attributionRepository,
                              StudentFinder studentFinder, CurrentPersonService currentPersonService, AuditTrail auditTrail, Clock clock) {
        this.campaignRepository = campaignRepository;
        this.attributionRepository = attributionRepository;
        this.studentFinder = studentFinder;
        this.currentPersonService = currentPersonService;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public CampaignAttributionResponse attribute(Long campaignId, Long prospectId, CampaignChannel channel) {
        Campaign campaign = campaignRepository.findLockedById(campaignId).orElseThrow(() -> new CampaignNotFoundException(campaignId));
        studentFinder.requireById(prospectId);
        Optional<ProspectCampaignAttribution> existing = attributionRepository.findByProspectIdAndCampaignId(prospectId, campaignId);
        if (existing.isPresent()) {
            return CampaignAttributionResponse.of(existing.get());
        }
        if (!campaign.isActive()) {
            throw new CampaignNotAttributableException();
        }
        Long actorPersonId = currentPersonService.resolveCurrentPerson().getId();
        ProspectCampaignAttribution attribution = ProspectCampaignAttribution.of(prospectId, campaignId, channel, actorPersonId,
                LocalDateTime.now(clock));
        attributionRepository.saveAndFlush(attribution);
        auditTrail.record(new AuditRecord(AuditAction.CAMPAIGN_PROSPECT_ATTRIBUTED, AuditEntityType.CAMPAIGN, campaignId, null,
                attribution.auditSnapshot(), null));
        return CampaignAttributionResponse.of(attribution);
    }
}
