package com.red_escuela.backend.billing.simulation.dto;

import com.red_escuela.backend.billing.discount.domain.EarlyPaymentSimulation;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import io.swagger.v3.oas.annotations.media.Schema;

public record SimulatedEarlyPaymentResponse(Long discountDefinitionId, String name, Integer limitDay, boolean applies, NonNegativeMoney saving, NonNegativeMoney appliedDiscount,
                                            NonNegativeMoney credit, @Schema(nullable = true) String discardCode) {

    public static SimulatedEarlyPaymentResponse of(EarlyPaymentSimulation simulation) {
        return new SimulatedEarlyPaymentResponse(simulation.discountDefinitionId(), simulation.ruleName(), simulation.limitDay(), simulation.applies(), simulation.saving(),
                simulation.appliedDiscount(), simulation.credit(), simulation.discardCode());
    }
}
