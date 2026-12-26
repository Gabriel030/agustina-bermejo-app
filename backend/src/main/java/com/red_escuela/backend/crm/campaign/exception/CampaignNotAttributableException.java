package com.red_escuela.backend.crm.campaign.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CampaignNotAttributableException extends ConflictException {

    public CampaignNotAttributableException() {
        super("Solo se puede atribuir un interesado a una campaña activa");
    }
}
