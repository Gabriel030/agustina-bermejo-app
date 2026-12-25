package com.red_escuela.backend.crm.campaign.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class CampaignOutsideDefinitionWindowException extends UnprocessableEntityException {

    public CampaignOutsideDefinitionWindowException() {
        super("La vigencia de la campaña excede la ventana de inscripción de la definición");
    }
}
