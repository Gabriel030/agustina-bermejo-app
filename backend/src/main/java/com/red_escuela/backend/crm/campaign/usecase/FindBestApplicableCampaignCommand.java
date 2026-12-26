package com.red_escuela.backend.crm.campaign.usecase;

public record FindBestApplicableCampaignCommand(Long prospectId, Long programId, Long cohortId) {
}
