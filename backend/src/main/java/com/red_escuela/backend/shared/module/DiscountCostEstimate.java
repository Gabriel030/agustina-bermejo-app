package com.red_escuela.backend.shared.module;

import com.red_escuela.backend.shared.domain.Money;

import java.util.Objects;
import java.util.Optional;

public record DiscountCostEstimate(Status status, Optional<Money> cost) {

    public enum Status {
        ESTIMATED,
        NO_EFFECTIVE_PRICE,
        NOT_APPLICABLE,
        DEFINITION_NOT_FOUND
    }

    public DiscountCostEstimate {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(cost, "cost");
        if ((status == Status.ESTIMATED) != cost.isPresent()) {
            throw new IllegalArgumentException("Only an ESTIMATED result carries a cost");
        }
    }

    public static DiscountCostEstimate estimated(Money cost) {
        return new DiscountCostEstimate(Status.ESTIMATED, Optional.of(cost));
    }

    public static DiscountCostEstimate withoutCost(Status status) {
        return new DiscountCostEstimate(status, Optional.empty());
    }
}
