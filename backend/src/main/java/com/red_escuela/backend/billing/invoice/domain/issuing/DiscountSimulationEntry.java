package com.red_escuela.backend.billing.invoice.domain.issuing;

import java.util.Objects;

public record DiscountSimulationEntry(InvoiceDiscountCandidate candidate, boolean winner, String discardCode, String discardReason) {

    public DiscountSimulationEntry {
        Objects.requireNonNull(candidate, "candidate");
        if (winner != (discardCode == null)) {
            throw new IllegalArgumentException("A discount either wins or has a discard code");
        }
    }

    public static DiscountSimulationEntry won(InvoiceDiscountCandidate candidate) {
        return new DiscountSimulationEntry(candidate, true, null, null);
    }

    public static DiscountSimulationEntry discarded(InvoiceDiscountCandidate candidate, String code, String reason) {
        return new DiscountSimulationEntry(candidate, false, Objects.requireNonNull(code, "code"), reason);
    }
}
