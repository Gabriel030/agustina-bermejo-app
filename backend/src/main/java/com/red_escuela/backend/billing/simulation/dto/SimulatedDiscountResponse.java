package com.red_escuela.backend.billing.simulation.dto;

import com.red_escuela.backend.billing.invoice.domain.DiscountType;
import com.red_escuela.backend.billing.invoice.domain.issuing.DiscountSimulationEntry;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;

public record SimulatedDiscountResponse(DiscountType discountType, String name, NonNegativeMoney saving, Integer priority, boolean winner, String discardCode, String discardReason) {

    public static SimulatedDiscountResponse of(DiscountSimulationEntry entry) {
        return new SimulatedDiscountResponse(entry.candidate().discountType(), entry.candidate().discountName(), entry.candidate().discountAmount(), entry.candidate().priority(),
                entry.winner(), entry.discardCode(), entry.discardReason());
    }
}
