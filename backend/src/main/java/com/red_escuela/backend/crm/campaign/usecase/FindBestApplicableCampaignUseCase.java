package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.dto.ApplicableCampaignResponse;

import java.util.Optional;

public interface FindBestApplicableCampaignUseCase {

    Optional<ApplicableCampaignResponse> findBestApplicableCampaign(FindBestApplicableCampaignCommand command);
}
