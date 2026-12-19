package com.red_escuela.backend.billing.run.domain;

import java.util.List;
import java.util.Objects;

public record BillingInvariantViolations(BillingInvariantCheck check, List<String> details) {
    public static final int SATURATION_LIMIT = 1000;

    public BillingInvariantViolations {
        Objects.requireNonNull(check, "check");
        details = List.copyOf(details);
    }

    public int count() {
        return details.size();
    }

    public boolean saturated() {
        return details.size() >= SATURATION_LIMIT;
    }
}
