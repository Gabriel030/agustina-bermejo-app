package com.red_escuela.backend.billing.invoice.operation;

import org.junit.jupiter.api.Tag;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingContext;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingSimulation;
import com.red_escuela.backend.billing.invoice.policy.issuing.ChargeKeyNotAlreadyUsedPolicy;
import com.red_escuela.backend.billing.pricing.exception.NoEffectivePriceException;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.policy.PolicySet;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static com.red_escuela.backend.billing.invoice.operation.IssuingTestData.ars;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("D-566")
class InvoiceIssuingSimulatorQuoteTest {
    private static final LocalDate ISSUE_DATE = LocalDate.of(2027, 2, 1);

    private final InvoiceIssuingContextLoader contextLoader = mock(InvoiceIssuingContextLoader.class);
    private final InvoiceDiscountCandidateStrategy strategy = mock(InvoiceDiscountCandidateStrategy.class);
    private final InvoiceDiscountCalculator calculator = new InvoiceDiscountCalculator(new InvoiceIssuingOperationConfiguration().invoiceDiscountSelectionPolicySet());

    private InvoiceIssuingSimulator simulator(PolicySet<InvoiceIssuingContext> policies) {
        when(strategy.origin()).thenReturn(com.red_escuela.backend.billing.invoice.domain.issuing.DiscountCandidateOrigin.STUDENT_DISCOUNT);
        return new InvoiceIssuingSimulator(contextLoader, policies, new InvoiceDiscountSelector(List.of(strategy), calculator), calculator);
    }

    @Test
    void quotingWithoutLocksUsesTheLockFreeLoaderAndNeverTheLockingOne() {
        InvoiceIssuingContext context = IssuingTestData.context(IssuingTestData.monthly(), Currency.ARS, null, null);
        when(contextLoader.loadContextWithoutLocks(context.request(), ISSUE_DATE)).thenReturn(context);
        when(strategy.findDiscountCandidatesForInvoice(context)).thenReturn(List.of());

        InvoiceIssuingSimulation result = simulator(PolicySet.of(List.of())).quoteInvoiceWithoutLocks(context.request(), ISSUE_DATE);

        assertThat(result).isInstanceOfSatisfying(InvoiceIssuingSimulation.InvoiceWouldBeIssued.class, issued -> assertThat(issued.total()).isEqualTo(ars("100.00")));
        verify(contextLoader, never()).loadContextLockingRecipient(any());
    }

    @Test
    void quotingAppliesTheSameDiscountsAsTheLockingSimulation() {
        InvoiceIssuingContext context = IssuingTestData.context(IssuingTestData.monthly(), Currency.ARS, null, null);
        var scholarship = IssuingTestData.candidate(com.red_escuela.backend.billing.invoice.domain.DiscountType.SCHOLARSHIP, 1,
                com.red_escuela.backend.billing.invoice.domain.InvoiceType.MONTHLY_INSTALLMENT, "100.00", "30.00");
        when(contextLoader.loadContextWithoutLocks(context.request(), ISSUE_DATE)).thenReturn(context);
        when(strategy.findDiscountCandidatesForInvoice(context)).thenReturn(List.of(scholarship));

        InvoiceIssuingSimulation result = simulator(PolicySet.of(List.of())).quoteInvoiceWithoutLocks(context.request(), ISSUE_DATE);

        assertThat(result).isInstanceOfSatisfying(InvoiceIssuingSimulation.InvoiceWouldBeIssued.class, issued -> assertThat(issued.total()).isEqualTo(ars("70.00")));
    }

    @Test
    void quotingWithoutAnEffectivePriceReportsNoPrice() {
        InvoiceIssuingContext context = IssuingTestData.context(IssuingTestData.monthly(), Currency.ARS, null, null);
        when(contextLoader.loadContextWithoutLocks(context.request(), ISSUE_DATE)).thenThrow(new NoEffectivePriceException(context.request().feeType(), ISSUE_DATE));

        assertThat(simulator(PolicySet.of(List.of())).quoteInvoiceWithoutLocks(context.request(), ISSUE_DATE)).isInstanceOf(InvoiceIssuingSimulation.InvoiceWouldHaveNoPrice.class);
    }

    @Test
    void quotingAnAlreadyIssuedChargeReportsAlreadyIssued() {
        InvoiceIssuingContext context = IssuingTestData.context(IssuingTestData.monthly(), Currency.ARS, 99L, null);
        when(contextLoader.loadContextWithoutLocks(context.request(), ISSUE_DATE)).thenReturn(context);

        InvoiceIssuingSimulation result = simulator(PolicySet.of(List.of(new ChargeKeyNotAlreadyUsedPolicy()))).quoteInvoiceWithoutLocks(context.request(), ISSUE_DATE);

        assertThat(result).isEqualTo(new InvoiceIssuingSimulation.InvoiceWouldBeAlreadyIssued(99L));
    }

    @Test
    void theLockingSimulationStillUsesTheLockingLoaderOnly() {
        InvoiceIssuingContext context = IssuingTestData.context(IssuingTestData.monthly(), Currency.ARS, null, null);
        when(contextLoader.loadContextLockingRecipient(context.request())).thenReturn(context);
        when(strategy.findDiscountCandidatesForInvoice(context)).thenReturn(List.of());

        simulator(PolicySet.of(List.of())).simulateInvoiceIssuing(context.request());

        verify(contextLoader, never()).loadContextWithoutLocks(any(), any());
    }
}
