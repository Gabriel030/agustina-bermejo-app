package com.red_escuela.backend.notification.delivery.domain;

import java.util.List;

public enum DeliveryStatus {
    QUEUED,
    SENT,
    SENT_SIMULATED,
    DELIVERED,
    READ,
    SUPPRESSED,
    DEFERRED,
    DISCARDED,
    FAILED;

    public static final List<DeliveryStatus> LEFT_THE_PROVIDER = List.of(SENT, SENT_SIMULATED, DELIVERED, READ);

    public boolean requiresReason() {
        return this == SUPPRESSED || this == DEFERRED || this == DISCARDED || this == FAILED;
    }

    public boolean isWaitingForDispatch() {
        return this == QUEUED || this == DEFERRED;
    }
}
