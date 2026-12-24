package com.red_escuela.backend.notification.delivery.domain;

public enum EmailDeliveryEventType {
    DELIVERED,
    HARD_BOUNCE,
    BLOCKED,
    INVALID_ADDRESS,
    PROVIDER_ERROR,
    SPAM_COMPLAINT,
    IGNORED;

    public boolean revokesConsent() {
        return this == HARD_BOUNCE || this == INVALID_ADDRESS || this == SPAM_COMPLAINT;
    }

    public boolean suppressesAddress() {
        return this == HARD_BOUNCE || this == INVALID_ADDRESS;
    }

    public boolean isDefinitiveFailure() {
        return this == HARD_BOUNCE || this == BLOCKED || this == INVALID_ADDRESS || this == PROVIDER_ERROR;
    }
}
