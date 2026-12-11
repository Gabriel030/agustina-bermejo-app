package com.red_escuela.backend.billing.invoice.domain.issuing;

import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.domain.policy.PolicyEvaluationResult;

import java.util.List;

public sealed interface InvoiceIssuingSimulation {

    record InvoiceWouldBeIssued(NonNegativeMoney listPrice, NonNegativeMoney marketingDiscount, NonNegativeMoney priceWithMarketing,
                                List<DiscountSimulationEntry> discounts, NonNegativeMoney total) implements InvoiceIssuingSimulation {

        public InvoiceWouldBeIssued {
            discounts = List.copyOf(discounts);
        }
    }

    record InvoiceWouldBeAlreadyIssued(Long invoiceId) implements InvoiceIssuingSimulation {
    }

    record InvoiceWouldBeRejected(PolicyEvaluationResult evaluationResult) implements InvoiceIssuingSimulation {
    }

    record InvoiceWouldHaveNoPrice() implements InvoiceIssuingSimulation {
    }
}
