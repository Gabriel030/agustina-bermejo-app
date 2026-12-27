package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.dto.ApplicableCampaignResponse;
import com.red_escuela.backend.crm.campaign.entity.Campaign;
import com.red_escuela.backend.crm.campaign.specialist.ApplicableCampaignFinder;
import com.red_escuela.backend.crm.campaign.specialist.BestCampaignSelector;
import com.red_escuela.backend.shared.UseCase;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@UseCase
public class FindBestApplicableCampaignService implements FindBestApplicableCampaignUseCase {

    private final ApplicableCampaignFinder finder;
    private final BestCampaignSelector selector;
    private final Clock clock;

    public FindBestApplicableCampaignService(ApplicableCampaignFinder finder, BestCampaignSelector selector, Clock clock) {
        this.finder = finder;
        this.selector = selector;
        this.clock = clock;
    }

    @Override
    public Optional<ApplicableCampaignResponse> findBestApplicableCampaign(FindBestApplicableCampaignCommand command) {
        LocalDate today = LocalDate.now(clock);
        List<Campaign> candidates = command.prospectId() == null
                ? finder.findForOffering(command.programId(), command.cohortId(), today)
                : finder.findFor(command.prospectId(), command.programId(), command.cohortId(), today);
        return selector.select(candidates, today);
    }
}
