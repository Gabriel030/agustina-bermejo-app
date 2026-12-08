package com.red_escuela.backend.identity.entity;

import java.time.LocalDate;

public enum PreceptorCoveragePhase {
    UPCOMING,
    CURRENT,
    EXPIRED,
    ENDED_EARLY,
    CANCELLED;

    public static PreceptorCoveragePhase of(PreceptorCoverageStatus status, LocalDate startsOn, LocalDate endsOn, LocalDate today) {
        return switch (status) {
            case CANCELLED -> CANCELLED;
            case ENDED_EARLY -> ENDED_EARLY;
            case ACTIVE -> today.isBefore(startsOn) ? UPCOMING : today.isAfter(endsOn) ? EXPIRED : CURRENT;
        };
    }
}
