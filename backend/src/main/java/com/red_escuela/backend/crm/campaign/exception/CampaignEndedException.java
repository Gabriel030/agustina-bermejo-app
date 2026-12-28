package com.red_escuela.backend.crm.campaign.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CampaignEndedException extends ConflictException {

    public CampaignEndedException() {
        super("La campaña ya terminó y no se puede activar");
    }
}
