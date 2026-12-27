package com.red_escuela.backend.billing.simulation.domain;

import java.time.LocalDate;
import java.util.Objects;

public record HypotheticalPayment(LocalDate date) {

    public static HypotheticalPayment none() {
        return new HypotheticalPayment(null);
    }

    public static HypotheticalPayment on(LocalDate date) {
        return new HypotheticalPayment(Objects.requireNonNull(date, "date"));
    }

    public boolean isAssumed() {
        return date != null;
    }
}
