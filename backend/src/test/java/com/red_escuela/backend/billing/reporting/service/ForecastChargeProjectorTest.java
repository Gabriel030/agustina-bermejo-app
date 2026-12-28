package com.red_escuela.backend.billing.reporting.service;

import org.junit.jupiter.api.Tag;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.entity.PaymentPlanCadence;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingRequest;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingSimulation;
import com.red_escuela.backend.billing.invoice.operation.InvoiceIssuingSimulator;
import com.red_escuela.backend.billing.planning.TestTemplateTerms;
import com.red_escuela.backend.billing.planning.domain.PaymentPlanCoverage;
import com.red_escuela.backend.billing.planning.domain.ProgramInvoicePlanningFacts;
import com.red_escuela.backend.billing.planning.domain.YearCycles;
import com.red_escuela.backend.billing.planning.service.CourseMonthlyInvoicePlanner;
import com.red_escuela.backend.billing.planning.service.ProgramMonthlyInvoicePlanner;
import com.red_escuela.backend.billing.reporting.domain.ForecastAssumptions;
import com.red_escuela.backend.billing.reporting.domain.ForecastCharge;
import com.red_escuela.backend.billing.reporting.domain.ForecastEnrollmentRef;
import com.red_escuela.backend.billing.reporting.domain.ForecastEnrollmentStanding;
import com.red_escuela.backend.billing.reporting.domain.ForecastOffer;
import com.red_escuela.backend.billing.reporting.domain.ForecastOfferType;
import com.red_escuela.backend.billing.reporting.domain.ForecastPossibleFact;
import com.red_escuela.backend.billing.reporting.domain.ForecastProjection;
import com.red_escuela.backend.billing.reporting.domain.ForecastSkip;
import com.red_escuela.backend.billing.service.CourseInvoicePlanningContextLoader;
import com.red_escuela.backend.billing.service.EnrollmentFeeRequirementService;
import com.red_escuela.backend.billing.service.InvoicePlanningContextLoader;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentFinder;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentBilling;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.policy.PolicyEvaluationResult;
import com.red_escuela.backend.shared.domain.policy.PolicyVerdict;
import com.red_escuela.backend.testsupport.TermFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Tag("D-566")
@Tag("D-567")
@Tag("D-569")
class ForecastChargeProjectorTest {
    private static final LocalDate CUTOFF = LocalDate.of(2026, 10, 10);
    private static final YearMonth OCTOBER = YearMonth.of(2026, 10);
    private static final ForecastOffer OFFER = new ForecastOffer(ForecastOfferType.PROGRAM, 5L, "Tecnicatura");
    private static final ForecastEnrollmentRef REF = new ForecastEnrollmentRef(OFFER, 10L);

    private final ProgramEnrollmentFinder programEnrollmentFinder = mock(ProgramEnrollmentFinder.class);
    private final InvoicePlanningContextLoader programContextLoader = mock(InvoicePlanningContextLoader.class);
    private final EnrollmentFeeRequirementService enrollmentFeeService = mock(EnrollmentFeeRequirementService.class);
    private final InvoiceIssuingSimulator simulator = mock(InvoiceIssuingSimulator.class);
    private final ForecastChargeProjector projector = new ForecastChargeProjector(programEnrollmentFinder, mock(CourseEnrollmentFinder.class), programContextLoader,
            mock(CourseInvoicePlanningContextLoader.class), enrollmentFeeService, simulator, new ProgramMonthlyInvoicePlanner(), new CourseMonthlyInvoicePlanner());
    private final List<InvoiceIssuingRequest> quotedRequests = new ArrayList<>();
    private final List<LocalDate> quotedIssueDates = new ArrayList<>();

    @BeforeEach
    void stubActiveEnrollmentWithAMonthlyPlan() {
        ProgramEnrollmentBilling enrollment = new ProgramEnrollmentBilling(10L, 1L, 5L, Currency.ARS, ProgramEnrollmentStatus.ENROLLED, LocalDateTime.of(2026, 3, 1, 0, 0),
                null, null, null, null);
        when(programEnrollmentFinder.requireBilling(10L)).thenReturn(enrollment);
        ProgramYearBillingTemplate template = template();
        when(programContextLoader.load(anyLong(), any(), any(), any())).thenAnswer(invocation -> {
            YearMonth month = invocation.getArgument(1);
            YearCycles cycles = new YearCycles(List.of(TestTemplateTerms.cycleOf(template, month.getYear())), null);
            return new InvoicePlanningContextLoader.PlanningContext(new ProgramInvoicePlanningFacts(10L, month, CUTOFF, true, false, false, false, false, null,
                    PaymentPlanCoverage.ofCadence(PaymentPlanCadence.MONTHLY), true, cycles, List.of(), Set.of(YearMonth.of(2026, 9)), Map.of(), null, null, null, CUTOFF), null);
        });
        when(enrollmentFeeService.statusOf(enrollment)).thenReturn(List.of(obligation(true)));
        when(simulator.quoteInvoiceWithoutLocks(any(), any())).thenAnswer(invocation -> {
            quotedRequests.add(invocation.getArgument(0));
            quotedIssueDates.add(invocation.getArgument(1));
            return new InvoiceIssuingSimulation.InvoiceWouldBeIssued(ars("1000"), ars("0"), ars("1000"), List.of(), ars("900"));
        });
    }

    private static ProgramYearBillingTemplate template() {
        Term term = TermFixtures.newTerm();
        term.setYear(2026);
        term.setStartDate(LocalDateTime.of(2026, 3, 1, 0, 0));
        term.setEndDate(LocalDateTime.of(2026, 12, 31, 23, 59));
        ProgramYearBillingTemplate template = new ProgramYearBillingTemplate();
        template.setId(1L);
        template.setTerm(term);
        TestTemplateTerms.setRecurringFeeInvoicesCount(template, 10);
        TestTemplateTerms.configureEnrollmentFees(template, 1, 2, null);
        return template;
    }

    private static NonNegativeMoney ars(String amount) {
        return NonNegativeMoney.of(new BigDecimal(amount), Currency.ARS);
    }

    private static EnrollmentFeeRequirementService.Obligation obligation(boolean satisfied) {
        return new EnrollmentFeeRequirementService.Obligation(1L, 1, 1, YearMonth.of(2026, 3), YearMonth.of(2026, 12), null, null, null, null, satisfied, null);
    }

    private ForecastProjection project(boolean scheduledIncreases) {
        return projector.project(List.of(REF), OCTOBER, 3, ForecastAssumptions.ofPoints(BigDecimal.ZERO, BigDecimal.ZERO, scheduledIncreases), CUTOFF);
    }

    @Test
    void settledEnrollmentFeeProjectsEveryRemainingInstallmentWithTheQuotedAmountInItsDueMonth() {
        ForecastProjection projection = project(true);

        assertThat(projection.charges()).extracting(ForecastCharge::amount).containsOnly(Money.of(new BigDecimal("900"), Currency.ARS));
        assertThat(projection.charges()).extracting(ForecastCharge::month).containsExactly(YearMonth.of(2026, 10), YearMonth.of(2026, 11), YearMonth.of(2026, 12));
        assertThat(projection.possibles()).isEmpty();
    }

    @Test
    void settledEnrollmentFeeIsReportedInTheEnrollmentStanding() {
        ForecastProjection projection = project(true);

        assertThat(projection.enrollments()).containsExactly(new ForecastEnrollmentStanding(OFFER, 10L, true));
    }

    @Test
    void unpaidEnrollmentFeeIsReportedInTheEnrollmentStanding() {
        when(enrollmentFeeService.statusOf(programEnrollmentFinder.requireBilling(10L))).thenReturn(List.of(obligation(false)));

        ForecastProjection projection = project(true);

        assertThat(projection.enrollments()).containsExactly(new ForecastEnrollmentStanding(OFFER, 10L, false));
    }

    @Test
    void unpaidEnrollmentFeeMovesTheEnrollmentToPossiblesAndProjectsNothing() {
        when(enrollmentFeeService.statusOf(programEnrollmentFinder.requireBilling(10L))).thenReturn(List.of(obligation(false)));

        ForecastProjection projection = project(true);

        assertThat(projection.charges()).isEmpty();
        assertThat(projection.possibles()).containsExactly(new ForecastPossibleFact(ForecastPossibleFact.UNPAID_REQUEST, 1, Money.of(new BigDecimal("900"), Currency.ARS)));
    }

    @Test
    void scheduledIncreasesOffQuotesEveryInstallmentAtTheCutoffPriceDate() {
        project(false);

        assertThat(quotedRequests).isNotEmpty().allSatisfy(request -> assertThat(request.pricingDate()).isEqualTo(CUTOFF));
    }

    @Test
    void scheduledIncreasesOnQuotesEachInstallmentAtItsOwnPriceDate() {
        project(true);

        assertThat(quotedRequests).extracting(InvoiceIssuingRequest::pricingDate).containsExactly(CUTOFF, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 1));
        assertThat(quotedIssueDates).containsExactly(CUTOFF, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 1));
    }

    @Test
    void rejectedQuoteIsNotProjectedAndIsReportedAsSkippedWithItsCode() {
        when(simulator.quoteInvoiceWithoutLocks(any(), any())).thenReturn(new InvoiceIssuingSimulation.InvoiceWouldBeRejected(
                new PolicyEvaluationResult(List.of(PolicyVerdict.deny("SomePolicy", "SOME_CODE", "motivo")))));

        ForecastProjection projection = project(true);

        assertThat(projection.charges()).isEmpty();
        assertThat(projection.skipped()).containsExactly(new ForecastSkip(10L, "SOME_CODE"));
    }

    @Test
    void missingPriceIsNotProjectedAndIsReportedAsSkipped() {
        when(simulator.quoteInvoiceWithoutLocks(any(), any())).thenReturn(new InvoiceIssuingSimulation.InvoiceWouldHaveNoPrice());

        ForecastProjection projection = project(true);

        assertThat(projection.charges()).isEmpty();
        assertThat(projection.skipped()).containsExactly(new ForecastSkip(10L, "NO_EFFECTIVE_PRICE"));
    }

    @Test
    void alreadyIssuedQuoteIsNotProjectedToAvoidCountingItTwice() {
        when(simulator.quoteInvoiceWithoutLocks(any(), any())).thenReturn(new InvoiceIssuingSimulation.InvoiceWouldBeAlreadyIssued(5L));

        ForecastProjection projection = project(true);

        assertThat(projection.charges()).isEmpty();
        assertThat(projection.skipped()).containsExactly(new ForecastSkip(10L, "ALREADY_ISSUED"));
    }

    @Test
    void theProjectionNeverRequestsAnythingButTheLockFreeQuote() {
        project(true);

        ArgumentCaptor<InvoiceIssuingRequest> requests = ArgumentCaptor.forClass(InvoiceIssuingRequest.class);
        org.mockito.Mockito.verify(simulator, org.mockito.Mockito.times(3)).quoteInvoiceWithoutLocks(requests.capture(), any());
        org.mockito.Mockito.verifyNoMoreInteractions(simulator);
    }
}
