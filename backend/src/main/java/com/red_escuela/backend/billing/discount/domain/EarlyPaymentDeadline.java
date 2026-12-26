package com.red_escuela.backend.billing.discount.domain;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;

public final class EarlyPaymentDeadline {

    private EarlyPaymentDeadline() {
    }

    public static boolean isMetBy(LocalDate paymentDate, YearMonth period, int limitDay) {
        Objects.requireNonNull(paymentDate, "paymentDate");
        Objects.requireNonNull(period, "period");
        LocalDate deadline = period.atDay(limitDay);
        return !paymentDate.isAfter(deadline);
    }

    public static boolean isPastDueDate(LocalDate paymentDate, LocalDate dueDate) {
        Objects.requireNonNull(paymentDate, "paymentDate");
        Objects.requireNonNull(dueDate, "dueDate");
        return paymentDate.isAfter(dueDate);
    }
}
