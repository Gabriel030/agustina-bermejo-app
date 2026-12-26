package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.dto.ProgramApplicableCampaignResponse;

import java.util.Collection;
import java.util.List;

public interface FindBestApplicableCampaignsByProgramsUseCase {

    List<ProgramApplicableCampaignResponse> findBestApplicableCampaignsByPrograms(Collection<Long> programIds);
}
