package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.dto.ProgramApplicableCampaignResponse;
import com.red_escuela.backend.crm.campaign.entity.Campaign;
import com.red_escuela.backend.crm.campaign.specialist.ApplicableCampaignFinder;
import com.red_escuela.backend.crm.campaign.specialist.BestCampaignSelector;
import com.red_escuela.backend.shared.UseCase;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@UseCase
public class FindBestApplicableCampaignsByProgramsService implements FindBestApplicableCampaignsByProgramsUseCase {

    private final ApplicableCampaignFinder finder;
    private final BestCampaignSelector selector;
    private final Clock clock;

    public FindBestApplicableCampaignsByProgramsService(ApplicableCampaignFinder finder, BestCampaignSelector selector, Clock clock) {
        this.finder = finder;
        this.selector = selector;
        this.clock = clock;
    }

    @Override
    public List<ProgramApplicableCampaignResponse> findBestApplicableCampaignsByPrograms(Collection<Long> programIds) {
        LocalDate today = LocalDate.now(clock);
        Map<Long, List<Campaign>> campaignsByProgram = finder.findForPrograms(programIds, today);
        return campaignsByProgram.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .flatMap(entry -> selector.select(entry.getValue(), today)
                        .map(best -> new ProgramApplicableCampaignResponse(entry.getKey(), best)).stream())
                .toList();
    }
}
