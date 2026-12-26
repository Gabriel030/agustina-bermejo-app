package com.red_escuela.backend.crm.campaign.specialist;

import com.red_escuela.backend.crm.campaign.domain.CampaignStatus;
import com.red_escuela.backend.crm.campaign.entity.Campaign;
import com.red_escuela.backend.crm.campaign.repository.CampaignRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class ApplicableCampaignFinder {

    private final CampaignRepository campaignRepository;

    public ApplicableCampaignFinder(CampaignRepository campaignRepository) {
        this.campaignRepository = campaignRepository;
    }

    public List<Campaign> findFor(Long prospectId, Long programId, Long cohortId, LocalDate approvedOn) {
        return campaignRepository.findByStatusAttributedTo(CampaignStatus.ACTIVE, prospectId).stream()
                .filter(campaign -> campaign.coversEnrollment(programId, cohortId, approvedOn))
                .toList();
    }

    public List<Campaign> findForOffering(Long programId, Long cohortId, LocalDate onDate) {
        return campaignRepository.findByStatusAndProgramIdOrderById(CampaignStatus.ACTIVE, programId).stream()
                .filter(campaign -> campaign.coversEnrollment(programId, cohortId, onDate))
                .toList();
    }

    public Map<Long, List<Campaign>> findForPrograms(Collection<Long> programIds, LocalDate onDate) {
        return campaignRepository.findByStatusAndProgramIdInOrderById(CampaignStatus.ACTIVE, programIds).stream()
                .filter(campaign -> campaign.isActiveOn(onDate))
                .collect(Collectors.groupingBy(Campaign::getProgramId));
    }
}
