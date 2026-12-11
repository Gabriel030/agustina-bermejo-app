package com.red_escuela.backend.billing.simulation.service;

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
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Function;

@Service
public class FeeSimulationService {
    private final ProgramEnrollmentFinder programEnrollmentFinder;
    private final InvoicePlanningContextLoader programContextLoader;
    private final ProgramMonthlyInvoicePlanner programPlanner;
    private final CourseInvoicePlanningContextLoader courseContextLoader;
    private final CourseMonthlyInvoicePlanner coursePlanner;
    private final InvoiceIssuingSimulator simulator;
    private final Clock clock;

    public FeeSimulationService(ProgramEnrollmentFinder programEnrollmentFinder, InvoicePlanningContextLoader programContextLoader, ProgramMonthlyInvoicePlanner programPlanner,
                                CourseInvoicePlanningContextLoader courseContextLoader, CourseMonthlyInvoicePlanner coursePlanner, InvoiceIssuingSimulator simulator, Clock clock) {
        this.programEnrollmentFinder = programEnrollmentFinder;
        this.programContextLoader = programContextLoader;
        this.programPlanner = programPlanner;
        this.courseContextLoader = courseContextLoader;
        this.coursePlanner = coursePlanner;
        this.simulator = simulator;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public FeeSimulation simulateProgramEnrollmentMonth(Long enrollmentId, YearMonth month) {
        LocalDate issueDate = LocalDate.now(clock);
        ProgramEnrollment enrollment = programEnrollmentFinder.find(enrollmentId);
        InvoicePlanningContextLoader.PlanningContext context = programContextLoader.load(enrollment, month, month.atDay(1), issueDate);
        MonthlyInvoicePlan plan = programPlanner.planInvoicesForMonth(context.facts(), InvoicePlanningScope.ALL);
        PaymentPlanSelection selection = context.selection();
        FeeSimulation simulation = simulationOf(plan, charge -> simulator.simulateInvoiceIssuing(
                InvoiceIssuingRequestFactory.createProgramEnrollmentRequest(enrollment, selection, charge, InvoiceIssuingReason.MONTHLY_RUN)));
        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        return simulation;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public FeeSimulation simulateCourseEnrollmentMonth(Long enrollmentId, YearMonth month) {
        LocalDate issueDate = LocalDate.now(clock);
        CourseInvoicePlanningContextLoader.CourseContext context = courseContextLoader.load(enrollmentId, month, month.atDay(1), issueDate);
        MonthlyInvoicePlan plan = coursePlanner.planInvoicesForMonth(context.facts());
        FeeSimulation simulation = simulationOf(plan, charge -> simulator.simulateInvoiceIssuing(
                InvoiceIssuingRequestFactory.createCourseEnrollmentRequest(context.enrollment(), context.selection(), charge, InvoiceIssuingReason.COURSE_MONTHLY_RUN)));
        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        return simulation;
    }

    private FeeSimulation simulationOf(MonthlyInvoicePlan plan, Function<PlannedInvoice, InvoiceIssuingSimulation> simulate) {
        List<SimulatedCharge> charges = plan.charges().stream().map(charge -> new SimulatedCharge(charge.kind(), charge.dueDate(), simulate.apply(charge))).toList();
        return new FeeSimulation(charges, plan.decisions().stream().map(InvoicePlanningDecision::code).toList());
    }

    public record SimulatedCharge(FeeType feeType, LocalDate dueDate, InvoiceIssuingSimulation simulation) {
    }

    public record FeeSimulation(List<SimulatedCharge> charges, List<String> planningDecisionCodes) {

        public FeeSimulation {
            charges = List.copyOf(charges);
            planningDecisionCodes = List.copyOf(planningDecisionCodes);
        }
    }
}
