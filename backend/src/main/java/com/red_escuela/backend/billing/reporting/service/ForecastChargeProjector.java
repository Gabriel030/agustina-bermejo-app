package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.billing.entity.PaymentPlanSelection;
import com.red_escuela.backend.billing.invoice.domain.InvoiceIssuingReason;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingRequest;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingSimulation;
import com.red_escuela.backend.billing.invoice.operation.InvoiceIssuingSimulator;
import com.red_escuela.backend.billing.invoice.service.InvoiceIssuingRequestFactory;
import com.red_escuela.backend.billing.planning.domain.PlannedInvoice;
import com.red_escuela.backend.billing.planning.service.CourseMonthlyInvoicePlanner;
import com.red_escuela.backend.billing.planning.service.FutureChargeCalendar;
import com.red_escuela.backend.billing.planning.service.ProgramMonthlyInvoicePlanner;
import com.red_escuela.backend.billing.reporting.domain.ForecastAssumptions;
import com.red_escuela.backend.billing.reporting.domain.ForecastCharge;
import com.red_escuela.backend.billing.reporting.domain.ForecastEnrollmentRef;
import com.red_escuela.backend.billing.reporting.domain.ForecastEnrollmentStanding;
import com.red_escuela.backend.billing.reporting.domain.ForecastOfferType;
import com.red_escuela.backend.billing.reporting.domain.ForecastPossibleFact;
import com.red_escuela.backend.billing.reporting.domain.ForecastProjection;
import com.red_escuela.backend.billing.reporting.domain.ForecastSkip;
import com.red_escuela.backend.billing.service.CourseInvoicePlanningContextLoader;
import com.red_escuela.backend.billing.service.EnrollmentFeeRequirementService;
import com.red_escuela.backend.billing.service.InvoicePlanningContextLoader;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentBilling;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentFinder;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentBilling;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Function;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class ForecastChargeProjector {
    private static final String ALREADY_ISSUED_CODE = "ALREADY_ISSUED";
    private static final String NO_EFFECTIVE_PRICE_CODE = "NO_EFFECTIVE_PRICE";
    private static final String REJECTED_CODE = "QUOTE_REJECTED";

    private final ProgramEnrollmentFinder programEnrollmentFinder;
    private final CourseEnrollmentFinder courseEnrollmentFinder;
    private final InvoicePlanningContextLoader programContextLoader;
    private final CourseInvoicePlanningContextLoader courseContextLoader;
    private final EnrollmentFeeRequirementService enrollmentFeeRequirementService;
    private final InvoiceIssuingSimulator simulator;
    private final FutureChargeCalendar calendar;

    public ForecastChargeProjector(ProgramEnrollmentFinder programEnrollmentFinder, CourseEnrollmentFinder courseEnrollmentFinder,
                                   InvoicePlanningContextLoader programContextLoader, CourseInvoicePlanningContextLoader courseContextLoader,
                                   EnrollmentFeeRequirementService enrollmentFeeRequirementService, InvoiceIssuingSimulator simulator,
                                   ProgramMonthlyInvoicePlanner programPlanner, CourseMonthlyInvoicePlanner coursePlanner) {
        this.programEnrollmentFinder = programEnrollmentFinder;
        this.courseEnrollmentFinder = courseEnrollmentFinder;
        this.programContextLoader = programContextLoader;
        this.courseContextLoader = courseContextLoader;
        this.enrollmentFeeRequirementService = enrollmentFeeRequirementService;
        this.simulator = simulator;
        this.calendar = new FutureChargeCalendar(programPlanner, coursePlanner);
    }

    @Transactional(readOnly = true)
    public ForecastProjection project(List<ForecastEnrollmentRef> enrollments, YearMonth from, int months, ForecastAssumptions assumptions, LocalDate cutoff) {
        YearMonth to = from.plusMonths(months - 1L);
        List<ForecastCharge> charges = new ArrayList<>();
        List<ForecastPossibleFact> possibles = new ArrayList<>();
        Set<ForecastSkip> skipped = new LinkedHashSet<>();
        List<ForecastEnrollmentStanding> standings = new ArrayList<>();
        for (ForecastEnrollmentRef ref : enrollments) {
            Projected projected = ref.offer().type() == ForecastOfferType.PROGRAM
                    ? projectProgramEnrollment(ref, from, to, assumptions, cutoff)
                    : projectCourseEnrollment(ref, from, to, assumptions, cutoff);
            charges.addAll(projected.charges());
            standings.add(new ForecastEnrollmentStanding(ref.offer(), ref.enrollmentId(), projected.enrollmentFeeSettled()));
            projected.possible().ifPresent(possibles::add);
            projected.skipCodes().forEach(code -> skipped.add(new ForecastSkip(ref.enrollmentId(), code)));
        }
        return new ForecastProjection(charges, possibles, new ArrayList<>(skipped), standings);
    }

    private record Projected(List<ForecastCharge> charges, Optional<ForecastPossibleFact> possible, Set<String> skipCodes,
                             boolean enrollmentFeeSettled) {
    }

    private record Quote(Money amount, String skipCode) {
    }

    private Projected projectProgramEnrollment(ForecastEnrollmentRef ref, YearMonth from, YearMonth to, ForecastAssumptions assumptions, LocalDate cutoff) {
        ProgramEnrollmentBilling enrollment = programEnrollmentFinder.requireBilling(ref.enrollmentId());
        AtomicReference<PaymentPlanSelection> selection = new AtomicReference<>();
        FutureChargeCalendar.FutureCharges planned = calendar.planProgramCharges(month -> {
            InvoicePlanningContextLoader.PlanningContext context = programContextLoader.load(ref.enrollmentId(), month, cutoff, cutoff);
            selection.compareAndSet(null, context.selection());
            return context.facts();
        }, from, to, cutoff);
        boolean enrollmentFeeSettled = isEnrollmentFeeSettled(enrollment, cutoff);
        return quotedProjection(ref, planned, assumptions, cutoff, enrollmentFeeSettled,
                charge -> InvoiceIssuingRequestFactory.createProgramEnrollmentRequest(enrollment, selection.get(), charge, InvoiceIssuingReason.MONTHLY_RUN));
    }

    private Projected projectCourseEnrollment(ForecastEnrollmentRef ref, YearMonth from, YearMonth to, ForecastAssumptions assumptions, LocalDate cutoff) {
        AtomicReference<CourseInvoicePlanningContextLoader.CourseContext> context = new AtomicReference<>();
        FutureChargeCalendar.FutureCharges planned = calendar.planCourseCharges(month -> {
            context.set(courseContextLoader.load(ref.enrollmentId(), month, cutoff, cutoff));
            return context.get().facts();
        }, from, to, cutoff);
        CourseEnrollmentBilling enrollment = courseEnrollmentFinder.requireBilling(ref.enrollmentId());
        return quotedProjection(ref, planned, assumptions, cutoff, true,
                charge -> InvoiceIssuingRequestFactory.createCourseEnrollmentRequest(enrollment, context.get().selection(), charge, InvoiceIssuingReason.COURSE_MONTHLY_RUN));
    }

    private Projected quotedProjection(ForecastEnrollmentRef ref, FutureChargeCalendar.FutureCharges planned, ForecastAssumptions assumptions, LocalDate cutoff,
                                       boolean enrollmentFeeSettled, Function<PlannedInvoice, InvoiceIssuingRequest> requestFactory) {
        List<ForecastCharge> charges = new ArrayList<>();
        Set<String> skipCodes = new LinkedHashSet<>(planned.skipCodes());
        Optional<ForecastPossibleFact> possible = Optional.empty();
        for (PlannedInvoice charge : planned.charges()) {
            Quote quote = quoteOf(charge, assumptions, cutoff, requestFactory);
            if (quote.amount() == null) {
                skipCodes.add(quote.skipCode());
            } else if (enrollmentFeeSettled) {
                charges.add(new ForecastCharge(ref.enrollmentId(), ref.offer(), YearMonth.from(charge.dueDate()), quote.amount()));
            } else if (possible.isEmpty()) {
                possible = Optional.of(new ForecastPossibleFact(ForecastPossibleFact.UNPAID_REQUEST, 1, quote.amount()));
            }
        }
        return new Projected(charges, possible, skipCodes, enrollmentFeeSettled);
    }

    private Quote quoteOf(PlannedInvoice charge, ForecastAssumptions assumptions, LocalDate cutoff,
                          Function<PlannedInvoice, InvoiceIssuingRequest> requestFactory) {
        LocalDate priceDate = assumptions.scheduledIncreases() ? charge.priceDate() : cutoff;
        PlannedInvoice priced = new PlannedInvoice(charge.kind(), charge.period(), charge.dueDate(), priceDate, charge.templateId(), charge.slot(), charge.reason(),
                charge.entry(), charge.upfront());
        LocalDate issueDate = charge.period().atDay(1).isAfter(cutoff) ? charge.period().atDay(1) : cutoff;
        InvoiceIssuingSimulation simulation = simulator.quoteInvoiceWithoutLocks(requestFactory.apply(priced), issueDate);
        return switch (simulation) {
            case InvoiceIssuingSimulation.InvoiceWouldBeIssued issued -> new Quote(issued.total().value(), null);
            case InvoiceIssuingSimulation.InvoiceWouldBeAlreadyIssued alreadyIssued -> new Quote(null, ALREADY_ISSUED_CODE);
            case InvoiceIssuingSimulation.InvoiceWouldHaveNoPrice noPrice -> new Quote(null, NO_EFFECTIVE_PRICE_CODE);
            case InvoiceIssuingSimulation.InvoiceWouldBeRejected rejected -> new Quote(null,
                    rejected.evaluationResult().firstDenial().map(denial -> denial.code()).orElse(REJECTED_CODE));
        };
    }

    private boolean isEnrollmentFeeSettled(ProgramEnrollmentBilling enrollment, LocalDate cutoff) {
        YearMonth cutoffMonth = YearMonth.from(cutoff);
        return enrollmentFeeRequirementService.statusOf(enrollment).stream()
                .filter(obligation -> !obligation.periodFrom().isAfter(cutoffMonth) && !obligation.periodTo().isBefore(cutoffMonth))
                .allMatch(EnrollmentFeeRequirementService.Obligation::satisfied);
    }
}
