package com.red_escuela.backend.billing.discount.service;

import com.red_escuela.backend.billing.discount.domain.DiscountDefinition;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionStatus;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionType;
import com.red_escuela.backend.billing.discount.domain.EarlyPaymentSimulation;
import com.red_escuela.backend.billing.discount.repository.DiscountDefinitionRepository;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingSimulation;
import com.red_escuela.backend.billing.planning.domain.PlannedInvoice;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Component
public class EarlyPaymentSimulator {
    private final DiscountDefinitionRepository definitionRepository;

    public EarlyPaymentSimulator(DiscountDefinitionRepository definitionRepository) {
        this.definitionRepository = definitionRepository;
    }

    @Transactional(readOnly = true)
    public Optional<EarlyPaymentSimulation> simulate(PlannedInvoice plannedCharge, InvoiceIssuingSimulation simulation, LocalDate paymentDate) {
        if (plannedCharge.kind() != FeeType.MONTHLY_INSTALLMENT || !(simulation instanceof InvoiceIssuingSimulation.InvoiceWouldBeIssued issued)) {
            return Optional.empty();
        }
        List<DiscountDefinition> rules = definitionRepository.findByDiscountTypeAndStatusOrderByIdAsc(DiscountDefinitionType.EARLY_PAYMENT, DiscountDefinitionStatus.ACTIVE);
        NonNegativeMoney appliedDiscount = issued.priceWithMarketing().minusNotBelowZero(issued.total());
        EarlyPaymentSimulation.Charge charge = new EarlyPaymentSimulation.Charge(plannedCharge.period(), plannedCharge.dueDate(), plannedCharge.upfront(), issued.priceWithMarketing(),
                appliedDiscount);
        return EarlyPaymentSimulation.evaluate(rules, charge, paymentDate);
    }
}
