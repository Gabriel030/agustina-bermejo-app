package com.red_escuela.backend.crm.campaign.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class CampaignPeriodInvalidException extends UnprocessableEntityException {

    public CampaignPeriodInvalidException() {
        super("La vigencia termina antes de empezar");
    }
}
