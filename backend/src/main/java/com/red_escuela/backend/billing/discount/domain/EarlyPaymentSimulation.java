package com.red_escuela.backend.billing.discount.domain;

import com.red_escuela.backend.shared.domain.NonNegativeMoney;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record EarlyPaymentSimulation(Long discountDefinitionId, String ruleName, Integer limitDay, NonNegativeMoney saving, NonNegativeMoney appliedDiscount, NonNegativeMoney credit,
                                     String discardCode) {

    public static final String ANNUAL_NOT_ELIGIBLE = "EARLY_PAYMENT_ANNUAL_NOT_ELIGIBLE";
    public static final String INSTALLMENT_OVERDUE = "EARLY_PAYMENT_INSTALLMENT_OVERDUE";
    public static final String AFTER_LIMIT_DAY = "EARLY_PAYMENT_AFTER_LIMIT_DAY";
    public static final String NOT_BETTER_THAN_APPLIED = "EARLY_PAYMENT_NOT_BETTER_THAN_APPLIED";

    public record Charge(YearMonth period, LocalDate dueDate, boolean upfront, NonNegativeMoney lineAmount, NonNegativeMoney appliedDiscount) {
    }

    public static Optional<EarlyPaymentSimulation> evaluate(List<DiscountDefinition> rules, Charge charge, LocalDate paymentDate) {
        List<DiscountDefinition> available = rules.stream().filter(rule -> rule.isAvailableForAcquisitionOn(paymentDate)).toList();
        if (available.isEmpty()) {
            return Optional.empty();
        }
        DiscountDefinition reference = latestLimitDayOf(available);
        if (charge.upfront()) {
            return Optional.of(discarded(reference, charge, ANNUAL_NOT_ELIGIBLE));
        }
        if (EarlyPaymentDeadline.isPastDueDate(paymentDate, charge.dueDate())) {
            return Optional.of(discarded(reference, charge, INSTALLMENT_OVERDUE));
        }
        List<DiscountDefinition> onTime = available.stream()
                .filter(rule -> EarlyPaymentDeadline.isMetBy(paymentDate, charge.period(), rule.getEarlyPaymentLimitDay()))
                .toList();
        if (onTime.isEmpty()) {
            return Optional.of(discarded(reference, charge, AFTER_LIMIT_DAY));
        }
        return Optional.of(bestOf(onTime, charge));
    }

    private static DiscountDefinition latestLimitDayOf(List<DiscountDefinition> available) {
        return available.stream().max(Comparator.comparing(DiscountDefinition::getEarlyPaymentLimitDay)).orElseThrow();
    }

    public boolean applies() {
        return discardCode == null;
    }

    private static EarlyPaymentSimulation bestOf(List<DiscountDefinition> onTime, Charge charge) {
        Optional<EarlyPaymentSimulation> best = onTime.stream()
                .map(rule -> quoted(rule, charge))
                .flatMap(Optional::stream)
                .max(Comparator.comparing(simulation -> simulation.credit().value().amount()));
        return best.orElseGet(() -> discarded(onTime.get(0), charge, NOT_BETTER_THAN_APPLIED));
    }

    private static Optional<EarlyPaymentSimulation> quoted(DiscountDefinition rule, Charge charge) {
        Optional<EarlyPaymentQuote> quote = EarlyPaymentQuote.of(rule.getId(), rule.getCalculation(), Optional.ofNullable(rule.getCapPerInvoice()), charge.lineAmount(),
                charge.appliedDiscount());
        return quote.map(found -> new EarlyPaymentSimulation(rule.getId(), rule.getName(), rule.getEarlyPaymentLimitDay(), found.saving(), found.appliedDiscount(), found.credit(), null));
    }

    private static EarlyPaymentSimulation discarded(DiscountDefinition rule, Charge charge, String code) {
        NonNegativeMoney zero = NonNegativeMoney.zero(charge.lineAmount().value().currency());
        return new EarlyPaymentSimulation(rule.getId(), rule.getName(), rule.getEarlyPaymentLimitDay(), zero, charge.appliedDiscount(), zero, code);
    }
}
