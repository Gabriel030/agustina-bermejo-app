package com.red_escuela.backend.crm.campaign.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CampaignStaleException extends ConflictException {

    public CampaignStaleException(Long campaignId) {
        super("La campaña " + campaignId + " cambió desde que se abrió");
    }
}
