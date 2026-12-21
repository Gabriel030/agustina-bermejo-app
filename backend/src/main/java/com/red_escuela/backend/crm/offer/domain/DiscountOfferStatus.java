package com.red_escuela.backend.crm.offer.domain;

import java.util.Set;

public enum DiscountOfferStatus {
    REQUESTED,
    APPROVED,
    REJECTED,
    EXPIRED,
    CANCELLED;

    public static final Set<DiscountOfferStatus> OPEN = Set.of(REQUESTED, APPROVED);

    public boolean isOpen() {
        return OPEN.contains(this);
    }
}
