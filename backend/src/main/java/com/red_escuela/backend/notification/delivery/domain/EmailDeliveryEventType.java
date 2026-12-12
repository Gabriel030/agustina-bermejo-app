package com.red_escuela.backend.notification.delivery.domain;

public enum EmailDeliveryEventType {
    DELIVERED,
    HARD_BOUNCE,
    BLOCKED,
    INVALID_ADDRESS,
    PROVIDER_ERROR,
    SPAM_COMPLAINT,
    IGNORED;

    public boolean isDefinitiveFailure() {
        return this == HARD_BOUNCE || this == BLOCKED || this == INVALID_ADDRESS || this == PROVIDER_ERROR;
    }
}
