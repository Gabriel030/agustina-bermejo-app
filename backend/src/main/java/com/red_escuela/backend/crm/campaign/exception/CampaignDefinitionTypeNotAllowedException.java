package com.red_escuela.backend.crm.campaign.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class CampaignDefinitionTypeNotAllowedException extends UnprocessableEntityException {

    public CampaignDefinitionTypeNotAllowedException() {
        super("Solo se puede hacer una campaña sobre una promoción o un ingreso de cohorte");
    }
}
