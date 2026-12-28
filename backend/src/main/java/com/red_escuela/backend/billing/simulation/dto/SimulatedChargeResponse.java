package com.red_escuela.backend.billing.simulation.dto;

import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingSimulation;
import com.red_escuela.backend.billing.simulation.service.FeeSimulationService.SimulatedCharge;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.domain.policy.PolicyViolation;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

public record SimulatedChargeResponse(FeeType feeType, LocalDate dueDate, SimulatedChargeOutcome outcome, @Schema(nullable = true) Long existingInvoiceId, List<String> rejectionCodes,
                                      @Schema(nullable = true) NonNegativeMoney listPrice, @Schema(nullable = true) NonNegativeMoney marketingDiscount,
                                      @Schema(nullable = true) NonNegativeMoney priceWithMarketing, @Schema(nullable = true) NonNegativeMoney total,
                                      List<SimulatedDiscountResponse> discounts, @Schema(nullable = true) SimulatedEarlyPaymentResponse earlyPayment) {

    public static SimulatedChargeResponse of(SimulatedCharge charge) {
        return switch (charge.simulation()) {
            case InvoiceIssuingSimulation.InvoiceWouldBeIssued issued -> new SimulatedChargeResponse(charge.feeType(), charge.dueDate(), SimulatedChargeOutcome.WOULD_BE_ISSUED,
                    null, List.of(), issued.listPrice(), issued.marketingDiscount(), issued.priceWithMarketing(), issued.total(),
                    issued.discounts().stream().map(SimulatedDiscountResponse::of).toList(), earlyPaymentOf(charge));
            case InvoiceIssuingSimulation.InvoiceWouldBeAlreadyIssued existing -> new SimulatedChargeResponse(charge.feeType(), charge.dueDate(),
                    SimulatedChargeOutcome.ALREADY_ISSUED, existing.invoiceId(), List.of(), null, null, null, null, List.of(), null);
            case InvoiceIssuingSimulation.InvoiceWouldBeRejected rejected -> new SimulatedChargeResponse(charge.feeType(), charge.dueDate(), SimulatedChargeOutcome.REJECTED,
                    null, rejected.evaluationResult().violations().stream().map(PolicyViolation::code).toList(), null, null, null, null, List.of(), null);
            case InvoiceIssuingSimulation.InvoiceWouldHaveNoPrice ignored -> new SimulatedChargeResponse(charge.feeType(), charge.dueDate(), SimulatedChargeOutcome.NO_PRICE,
                    null, List.of(), null, null, null, null, List.of(), null);
        };
    }

    private static SimulatedEarlyPaymentResponse earlyPaymentOf(SimulatedCharge charge) {
        if (charge.earlyPayment() == null) {
            return null;
        }
        return SimulatedEarlyPaymentResponse.of(charge.earlyPayment());
    }
}
