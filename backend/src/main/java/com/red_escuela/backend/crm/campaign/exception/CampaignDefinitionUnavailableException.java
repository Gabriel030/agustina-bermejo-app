package com.red_escuela.backend.crm.campaign.exception;

import com.red_escuela.backend.shared.exception.UnprocessableEntityException;

public class CampaignDefinitionUnavailableException extends UnprocessableEntityException {

    public CampaignDefinitionUnavailableException() {
        super("La definición de descuento no existe o está archivada");
    }
}
