package com.red_escuela.backend.crm.offer.exception;

import com.red_escuela.backend.shared.exception.ForbiddenException;

public class DiscountOfferAboveApprovalThresholdException extends ForbiddenException {

    public DiscountOfferAboveApprovalThresholdException() {
        super("La oferta supera el porcentaje que puede aprobar quien tiene el permiso de ofertas y queda pendiente del Director");
    }
}
