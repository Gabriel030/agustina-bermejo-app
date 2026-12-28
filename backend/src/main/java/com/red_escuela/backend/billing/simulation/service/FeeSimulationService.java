package com.red_escuela.backend.billing.simulation.service;

import com.red_escuela.backend.billing.discount.domain.EarlyPaymentSimulation;
import com.red_escuela.backend.billing.discount.service.EarlyPaymentSimulator;
import com.red_escuela.backend.billing.entity.PaymentPlanSelection;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceIssuingReason;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingSimulation;
import com.red_escuela.backend.billing.invoice.operation.InvoiceIssuingSimulator;
import com.red_escuela.backend.billing.invoice.service.InvoiceIssuingRequestFactory;
import com.red_escuela.backend.billing.planning.domain.InvoicePlanningDecision;
import com.red_escuela.backend.billing.planning.domain.InvoicePlanningScope;
import com.red_escuela.backend.billing.planning.domain.MonthlyInvoicePlan;
import com.red_escuela.backend.billing.planning.domain.PlannedInvoice;
import com.red_escuela.backend.billing.planning.service.CourseMonthlyInvoicePlanner;
import com.red_escuela.backend.billing.planning.service.ProgramMonthlyInvoicePlanner;
import com.red_escuela.backend.billing.service.CourseInvoicePlanningContextLoader;
import com.red_escuela.backend.billing.service.InvoicePlanningContextLoader;
import com.red_escuela.backend.billing.simulation.domain.HypotheticalPayment;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentBilling;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

@Service
public class FeeSimulationService {
    private final ProgramEnrollmentFinder programEnrollmentFinder;
    private final InvoicePlanningContextLoader programContextLoader;
    private final ProgramMonthlyInvoicePlanner programPlanner;
    private final CourseInvoicePlanningContextLoader courseContextLoader;
    private final CourseMonthlyInvoicePlanner coursePlanner;
    private final InvoiceIssuingSimulator simulator;
    private final EarlyPaymentSimulator earlyPaymentSimulator;

    public FeeSimulationService(ProgramEnrollmentFinder programEnrollmentFinder, InvoicePlanningContextLoader programContextLoader, ProgramMonthlyInvoicePlanner programPlanner,
                                CourseInvoicePlanningContextLoader courseContextLoader, CourseMonthlyInvoicePlanner coursePlanner, InvoiceIssuingSimulator simulator,
                                EarlyPaymentSimulator earlyPaymentSimulator) {
        this.programEnrollmentFinder = programEnrollmentFinder;
        this.programContextLoader = programContextLoader;
        this.programPlanner = programPlanner;
        this.courseContextLoader = courseContextLoader;
        this.coursePlanner = coursePlanner;
        this.simulator = simulator;
        this.earlyPaymentSimulator = earlyPaymentSimulator;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public FeeSimulation simulateProgramEnrollmentMonth(Long enrollmentId, YearMonth month, HypotheticalPayment payment) {
        LocalDate issueDate = month.atDay(1);
        ProgramEnrollmentBilling enrollment = programEnrollmentFinder.requireBilling(enrollmentId);
        InvoicePlanningContextLoader.PlanningContext context = programContextLoader.load(enrollmentId, month, month.atDay(1), issueDate);
        MonthlyInvoicePlan plan = programPlanner.planInvoicesForMonth(context.facts(), InvoicePlanningScope.ALL);
        PaymentPlanSelection selection = context.selection();
        FeeSimulation simulation = simulationOf(plan, payment, charge -> simulator.simulateInvoiceIssuing(
                InvoiceIssuingRequestFactory.createProgramEnrollmentRequest(enrollment, selection, charge, InvoiceIssuingReason.MONTHLY_RUN)));
        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        return simulation;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public FeeSimulation simulateCourseEnrollmentMonth(Long enrollmentId, YearMonth month, HypotheticalPayment payment) {
        LocalDate issueDate = month.atDay(1);
        CourseInvoicePlanningContextLoader.CourseContext context = courseContextLoader.load(enrollmentId, month, month.atDay(1), issueDate);
        MonthlyInvoicePlan plan = coursePlanner.planInvoicesForMonth(context.facts());
        FeeSimulation simulation = simulationOf(plan, payment, charge -> simulator.simulateInvoiceIssuing(
                InvoiceIssuingRequestFactory.createCourseEnrollmentRequest(context.enrollment(), context.selection(), charge, InvoiceIssuingReason.COURSE_MONTHLY_RUN)));
        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        return simulation;
    }

    private FeeSimulation simulationOf(MonthlyInvoicePlan plan, HypotheticalPayment payment, Function<PlannedInvoice, InvoiceIssuingSimulation> simulate) {
        List<SimulatedCharge> charges = plan.charges().stream().map(charge -> simulatedCharge(charge, payment, simulate.apply(charge))).toList();
        return new FeeSimulation(charges, plan.decisions().stream().map(InvoicePlanningDecision::code).toList());
    }

    private SimulatedCharge simulatedCharge(PlannedInvoice charge, HypotheticalPayment payment, InvoiceIssuingSimulation simulation) {
        Optional<EarlyPaymentSimulation> earlyPayment = earlyPaymentOf(charge, simulation, payment);
        return new SimulatedCharge(charge.kind(), charge.dueDate(), simulation, earlyPayment.orElse(null));
    }

    private Optional<EarlyPaymentSimulation> earlyPaymentOf(PlannedInvoice charge, InvoiceIssuingSimulation simulation, HypotheticalPayment payment) {
        if (!payment.isAssumed()) {
            return Optional.empty();
        }
        return earlyPaymentSimulator.simulate(charge, simulation, payment.date());
    }

    public record SimulatedCharge(FeeType feeType, LocalDate dueDate, InvoiceIssuingSimulation simulation, EarlyPaymentSimulation earlyPayment) {
    }

    public record FeeSimulation(List<SimulatedCharge> charges, List<String> planningDecisionCodes) {

        public FeeSimulation {
            charges = List.copyOf(charges);
            planningDecisionCodes = List.copyOf(planningDecisionCodes);
        }
    }
}
