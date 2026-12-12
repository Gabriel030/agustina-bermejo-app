package com.red_escuela.backend.billing.service;

import com.red_escuela.backend.billing.invoice.domain.InvoiceIssuingReason;
import com.red_escuela.backend.billing.entity.PaymentPlanSelection;
import com.red_escuela.backend.billing.planning.domain.MonthlyInvoicePlan;
import com.red_escuela.backend.billing.planning.domain.InvoicePlanningScope;
import com.red_escuela.backend.billing.planning.service.CourseMonthlyInvoicePlanner;
import com.red_escuela.backend.billing.planning.service.ProgramMonthlyInvoicePlanner;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.service.InvoiceIssuingService;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingRequest;
import com.red_escuela.backend.billing.invoice.service.InvoiceIssuingRequestFactory;
import com.red_escuela.backend.billing.planning.domain.PlannedInvoice;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingResult;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;

@Component
@org.springframework.transaction.annotation.Transactional
public class BillingTestTrigger {
    private final InvoicePlanningContextLoader contextLoader;
    private final CourseInvoicePlanningContextLoader courseContextLoader;
    private final ProgramMonthlyInvoicePlanner planner;
    private final CourseMonthlyInvoicePlanner coursePlanner;
    private final PlannedInvoiceIssuingService executor;
    private final PaymentPlanSelectionInvoiceIssuingService invoiceGenerationService;
    private final Clock clock;
    private final InvoiceIssuingService invoiceIssuingService;
    private final jakarta.persistence.EntityManager entityManager;
    private final com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder programEnrollmentFinder;

    public BillingTestTrigger(InvoicePlanningContextLoader contextLoader, CourseInvoicePlanningContextLoader courseContextLoader, ProgramMonthlyInvoicePlanner planner,
                              CourseMonthlyInvoicePlanner coursePlanner, PlannedInvoiceIssuingService executor, PaymentPlanSelectionInvoiceIssuingService invoiceGenerationService, Clock clock, InvoiceIssuingService invoiceIssuingService,
                              jakarta.persistence.EntityManager entityManager,
                              com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder programEnrollmentFinder) {
        this.programEnrollmentFinder = programEnrollmentFinder;
        this.entityManager = entityManager;
        this.invoiceIssuingService = invoiceIssuingService;
        this.contextLoader = contextLoader;
        this.courseContextLoader = courseContextLoader;
        this.planner = planner;
        this.coursePlanner = coursePlanner;
        this.executor = executor;
        this.invoiceGenerationService = invoiceGenerationService;
        this.clock = clock;
    }

    public void generateNextInstallmentForProgram(ProgramEnrollment enrollment, YearMonth month) {
        InvoicePlanningContextLoader.PlanningContext context = contextLoader.load(enrollment.getId(), month, LocalDate.now(clock));
        MonthlyInvoicePlan plan = planner.planInvoicesForMonth(context.facts(), InvoicePlanningScope.MONTHLY_INSTALLMENT_ONLY);
        executor.issuePlannedProgramInvoices(programEnrollmentFinder.requireBilling(enrollment.getId()), context.selection(), plan, InvoiceIssuingReason.MONTHLY_RUN);
    }

    public void generateNextInstallmentForCourse(CourseEnrollment enrollment, YearMonth month) {
        CourseInvoicePlanningContextLoader.CourseContext context = courseContextLoader.load(enrollment.getId(), month, LocalDate.now(clock));
        executor.issuePlannedCourseInvoices(context.enrollment(), context.selection(), coursePlanner.planInvoicesForMonth(context.facts()));
    }

    public void issueInvoicesForNewPaymentPlan(ProgramEnrollment enrollment, YearMonth month, LocalDate today) {
        invoiceGenerationService.issueInvoicesForNewPaymentPlan(programEnrollmentFinder.requireBilling(enrollment.getId()), month, today);
    }

    public void issueEntryFee(ProgramEnrollment enrollment) {
        issueEntryFee(enrollment, null);
    }

    public void issueEntryFee(ProgramEnrollment enrollment, PaymentPlanSelection selection) {
        var cohort = enrollment.getProgramCohort();
        var template = entityManager.find(com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate.class, cohort.getTemplateId());
        LocalDate today = LocalDate.now(clock);
        YearMonth entryMonth = YearMonth.from(cohort.getCursadaStart());
        int slot = com.red_escuela.backend.billing.planning.domain.YearCycle.of(template, com.red_escuela.backend.billing.planning.TestTemplateTerms.latest(template), entryMonth.getYear()).slotOf(entryMonth);
        LocalDate due = cohort.getCursadaStart().isBefore(today) ? today.plusDays(com.red_escuela.backend.billing.planning.TestTemplateTerms.latest(template).lateEnrollmentFeeDueDays()) : cohort.getCursadaStart();
        PlannedInvoice planned = new PlannedInvoice(FeeType.ENROLLMENT_FEE, entryMonth, due, today, template.getId(), slot, null, true, false);
        invoiceIssuingService.issueInvoiceInCallerTransaction(InvoiceIssuingRequestFactory.createProgramEnrollmentRequest(programEnrollmentFinder.requireBilling(enrollment.getId()), selection, planned,
                InvoiceIssuingReason.PAYMENT_PLAN_SELECTION));
    }

    public Invoice issueInstallment(ProgramEnrollment enrollment, YearMonth period, LocalDate dueDate) {
        PlannedInvoice planned = new PlannedInvoice(FeeType.MONTHLY_INSTALLMENT, period, dueDate, LocalDate.now(clock), null, null, null, false, false);
        InvoiceIssuingRequest request = InvoiceIssuingRequestFactory.createProgramEnrollmentRequest(programEnrollmentFinder.requireBilling(enrollment.getId()), null, planned, InvoiceIssuingReason.MONTHLY_RUN);
        return ((InvoiceIssuingResult.InvoiceIssued) invoiceIssuingService.issueInvoiceInNewTransaction(request)).invoice();
    }
}
