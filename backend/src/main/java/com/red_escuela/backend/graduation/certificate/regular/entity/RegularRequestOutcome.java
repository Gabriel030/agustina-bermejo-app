package com.red_escuela.backend.graduation.certificate.regular.entity;

import java.util.EnumSet;
import java.util.Set;

public enum RegularRequestOutcome {
    PENDING_STAFF,
    PENDING_APPROVAL,
    ISSUED,
    NOT_REGULAR,
    ALREADY_ISSUED,
    REJECTED;

    public static final Set<RegularRequestOutcome> AWAITING_STAFF = EnumSet.of(PENDING_STAFF, PENDING_APPROVAL);

    public boolean isAwaitingStaff() {
        return AWAITING_STAFF.contains(this);
    }
}
