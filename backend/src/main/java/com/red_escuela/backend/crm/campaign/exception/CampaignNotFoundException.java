package com.red_escuela.backend.crm.campaign.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class CampaignNotFoundException extends NotFoundException {

    public CampaignNotFoundException(Long campaignId) {
        super("No existe la campaña " + campaignId);
    }
}
