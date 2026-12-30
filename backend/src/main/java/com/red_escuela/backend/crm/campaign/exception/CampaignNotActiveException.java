package com.red_escuela.backend.crm.campaign.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CampaignNotActiveException extends ConflictException {

    public CampaignNotActiveException() {
        super("Solo se puede terminar una campaña activa");
    }
}
