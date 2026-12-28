package com.red_escuela.backend.crm.campaign.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CampaignNotDraftException extends ConflictException {

    public CampaignNotDraftException() {
        super("Solo se puede editar una campaña en borrador");
    }
}
