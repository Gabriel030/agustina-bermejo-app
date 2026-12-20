package com.red_escuela.backend.crm.collection.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public enum LastContactBucket {
    NEVER,
    UP_TO_3_DAYS,
    FOUR_TO_7_DAYS,
    OVER_7_DAYS;

    public static LastContactBucket of(LocalDate lastContact, LocalDate today) {
        if (lastContact == null) {
            return NEVER;
        }
        long days = ChronoUnit.DAYS.between(lastContact, today);
        if (days <= 3) {
            return UP_TO_3_DAYS;
        }
        return days <= 7 ? FOUR_TO_7_DAYS : OVER_7_DAYS;
    }
}
