package com.red_escuela.backend.crm.campaign.usecase;

public record SettleCampaignEnrollmentCommand(Long studentPersonId, Long programId, Long programEnrollmentId) {
}
