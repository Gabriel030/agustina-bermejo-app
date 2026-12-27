package com.red_escuela.backend.crm.offer.domain;

import java.util.Set;

public enum DiscountOfferStatus {
    REQUESTED,
    APPROVED,
    REJECTED,
    EXPIRED,
    CANCELLED,
    GRANTED,
    GRANT_FAILED,
    AWAITING_AUTHORIZATION;

    public static final Set<DiscountOfferStatus> OPEN = Set.of(REQUESTED, APPROVED);

    public static final Set<DiscountOfferStatus> HOLDING_RESERVATION = Set.of(APPROVED, GRANT_FAILED, AWAITING_AUTHORIZATION);

    public boolean isOpen() {
        return OPEN.contains(this);
    }
}
