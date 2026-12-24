package com.red_escuela.backend.billing.recipient.domain;

public enum VatCondition {
    RESPONSABLE_INSCRIPTO(true),
    MONOTRIBUTISTA(true),
    EXENTO(false),
    CONSUMIDOR_FINAL(false),
    NO_ALCANZADO(false);

    private final boolean requiresCuit;

    VatCondition(boolean requiresCuit) {
        this.requiresCuit = requiresCuit;
    }

    public boolean requiresCuit() {
        return requiresCuit;
    }

    public boolean acceptsDni() {
        return this == CONSUMIDOR_FINAL;
    }
}
