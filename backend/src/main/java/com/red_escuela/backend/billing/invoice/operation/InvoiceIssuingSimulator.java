package com.red_escuela.backend.billing.invoice.operation;

import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.issuing.DiscountSimulationEntry;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceDiscountCandidate;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingContext;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingRequest;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingSimulation;
import com.red_escuela.backend.billing.pricing.exception.NoEffectivePriceException;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.domain.policy.PolicySet;
import com.red_escuela.backend.shared.domain.policy.PolicyEvaluationResult;
import com.red_escuela.backend.shared.domain.policy.PolicyVerdict;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

@Component
public class InvoiceIssuingSimulator {
    private static final String ALREADY_ISSUED_CODE = "ALREADY_ISSUED";
    private static final String NOT_SELECTED_CODE = "DISCOUNT_NOT_SELECTED";
    private static final Long PREVIEW_ACCOUNT_ID = 0L;

    private final InvoiceIssuingContextLoader contextLoader;
    private final PolicySet<InvoiceIssuingContext> issuingPolicies;
    private final InvoiceDiscountSelector discountSelector;
    private final InvoiceDiscountCalculator discountCalculator;

    public InvoiceIssuingSimulator(InvoiceIssuingContextLoader contextLoader, PolicySet<InvoiceIssuingContext> issuingPolicies, InvoiceDiscountSelector discountSelector,
                                   InvoiceDiscountCalculator discountCalculator) {
        this.contextLoader = contextLoader;
        this.issuingPolicies = issuingPolicies;
        this.discountSelector = discountSelector;
        this.discountCalculator = discountCalculator;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public InvoiceIssuingSimulation simulateInvoiceIssuing(InvoiceIssuingRequest request) {
        return simulateWith(request, () -> contextLoader.loadContextLockingRecipient(request));
    }

    @Transactional(readOnly = true)
    public InvoiceIssuingSimulation quoteInvoiceWithoutLocks(InvoiceIssuingRequest request, LocalDate issueDate) {
        return simulateWith(request, () -> contextLoader.loadContextWithoutLocks(request, issueDate));
    }

    private InvoiceIssuingSimulation simulateWith(InvoiceIssuingRequest request, Supplier<InvoiceIssuingContext> contextSource) {
        InvoiceIssuingContext context;
        try {
            context = contextSource.get();
        } catch (NoEffectivePriceException noPrice) {
            return new InvoiceIssuingSimulation.InvoiceWouldHaveNoPrice();
        }
        PolicyEvaluationResult evaluation = issuingPolicies.evaluateRulesUntilFirstViolation(context);
        if (!evaluation.allowed()) {
            return simulationOfRejection(context, evaluation);
        }
        discountSelector.selectDiscountsWithoutLock(context);
        Invoice draft = InvoiceDraftAssembler.assembleDraftInvoice(context, PREVIEW_ACCOUNT_ID);
        NonNegativeMoney priceWithMarketing = context.facts().chargeAmount();
        NonNegativeMoney marketingDiscount = context.facts().marketingDiscountAmount();
        return new InvoiceIssuingSimulation.InvoiceWouldBeIssued(priceWithMarketing.plus(marketingDiscount), marketingDiscount, priceWithMarketing,
                entriesOf(request, context), draft.getAmounts().total());
    }

    private List<DiscountSimulationEntry> entriesOf(InvoiceIssuingRequest request, InvoiceIssuingContext context) {
        List<InvoiceDiscountCandidate> candidates = context.discountCandidates();
        return candidates.stream().map(candidate -> entryOf(request, context, candidate, candidates)).toList();
    }

    private DiscountSimulationEntry entryOf(InvoiceIssuingRequest request, InvoiceIssuingContext context, InvoiceDiscountCandidate candidate, List<InvoiceDiscountCandidate> candidates) {
        if (context.winningDiscounts().get(candidate.lineNumber()) == candidate) {
            return DiscountSimulationEntry.won(candidate);
        }
        PolicyVerdict denial = discountCalculator.evaluateCandidate(request.invoiceType(), candidate, candidates).firstDenial()
                .orElseGet(() -> PolicyVerdict.deny("InvoiceIssuingSimulator", NOT_SELECTED_CODE, "Se eligió otro descuento equivalente para este renglón"));
        return DiscountSimulationEntry.discarded(candidate, denial.code(), denial.reason());
    }

    private InvoiceIssuingSimulation simulationOfRejection(InvoiceIssuingContext context, PolicyEvaluationResult evaluation) {
        boolean alreadyIssued = context.chargeKeyAlreadyUsed() && evaluation.firstDenial().map(verdict -> ALREADY_ISSUED_CODE.equals(verdict.code())).orElse(false);
        return alreadyIssued
                ? new InvoiceIssuingSimulation.InvoiceWouldBeAlreadyIssued(context.facts().existingInvoiceId())
                : new InvoiceIssuingSimulation.InvoiceWouldBeRejected(evaluation);
    }
}
