package com.red_escuela.backend.crm.campaign.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class CampaignScopeInvalidException extends UnprocessableEntityException {

    public CampaignScopeInvalidException() {
        super("La carrera o la cohorte de la campaña no existe");
    }
}
