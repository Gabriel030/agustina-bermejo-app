package com.red_escuela.backend.billing.recipient.domain;

public enum BillingDocumentType {
    CUIT,
    CUIL,
    DNI;

    public boolean isTaxIdentifier() {
        return this == CUIT || this == CUIL;
    }
}
