package com.red_escuela.backend.crm.collection.domain;

import java.time.LocalDate;

public enum NextTaskBucket {
    OVERDUE,
    TODAY,
    UPCOMING,
    NONE;

    public static NextTaskBucket of(LocalDate dueDate, LocalDate today) {
        if (dueDate == null) {
            return NONE;
        }
        if (dueDate.isBefore(today)) {
            return OVERDUE;
        }
        return dueDate.isEqual(today) ? TODAY : UPCOMING;
    }
}
