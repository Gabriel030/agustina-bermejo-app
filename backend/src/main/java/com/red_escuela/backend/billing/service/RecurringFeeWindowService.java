package com.red_escuela.backend.billing.service;

import com.red_escuela.backend.billing.configuration.service.YearCycleFactory;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentBilling;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.YearMonth;
import com.red_escuela.backend.billing.planning.domain.YearCycle;
import com.red_escuela.backend.billing.planning.domain.YearCycles;
import com.red_escuela.backend.billing.repository.ProgramYearBillingTemplateRepository;

@Service
public class RecurringFeeWindowService {
    private final InvoiceRepository invoiceRepository;
    private final ProgramEnrollmentFinder programEnrollmentFinder;
    private final ProgramYearBillingTemplateRepository templateRepository;
    private final YearCycleFactory cycleFactory;
    private final Clock clock;

    public RecurringFeeWindowService(InvoiceRepository invoiceRepository, ProgramEnrollmentFinder programEnrollmentFinder,
                                        ProgramYearBillingTemplateRepository templateRepository, YearCycleFactory cycleFactory, Clock clock) {
        this.templateRepository = templateRepository;
        this.cycleFactory = cycleFactory;
        this.clock = clock;
        this.invoiceRepository = invoiceRepository;
        this.programEnrollmentFinder = programEnrollmentFinder;
    }

    public boolean canBeBilled(ProgramEnrollment programEnrollment, YearMonth period) {
        YearCycle cycle = cycleFor(programEnrollment, period);
        if (cycle == null) {
            return false;
        }
        long generated = generatedInCycle(programEnrollment, cycle);
        return cycle.installmentRangeContains(period) && generated < cycle.yearTerms().recurringFeeInvoicesCount();
    }

    public int remainingInvoices(ProgramEnrollment programEnrollment) {
        YearCycle cycle = cycleFor(programEnrollment, YearMonth.now(clock));
        if (cycle == null) {
            ProgramYearBillingTemplate template = fallbackTemplate(programEnrollment);
            if (template == null) {
                return 0;
            }
            cycle = cycleFactory.cycleOf(template, YearMonth.now(clock).getYear());
        }
        return cycle.yearTerms().remainingInstallments(generatedInCycle(programEnrollment, cycle));
    }

    public boolean canBeBilled(CourseEnrollmentBilling enrollment, YearMonth period) {
        return enrollment.canGenerateInvoice(period, recurringFeeInvoicesGeneratedInTerm(enrollment));
    }

    public Integer remainingInvoices(CourseEnrollmentBilling enrollment) {
        return enrollment.remainingInvoices(recurringFeeInvoicesGeneratedInTerm(enrollment));
    }

    private long generatedInCycle(ProgramEnrollment programEnrollment, YearCycle cycle) {
        return invoiceRepository.findByProgramEnrollmentIdOrderByPeriod(programEnrollment.getId()).stream()
                .filter(i -> i.getFeeType() == FeeType.MONTHLY_INSTALLMENT && !i.getPrimaryLine().getChargeKeyReleased())
                .filter(i -> cycle.installmentRangeContains(i.getPeriod()))
                .count();
    }

    private YearCycle cycleFor(ProgramEnrollment programEnrollment, YearMonth period) {
        ProgramEnrollment managed = managedProgramEnrollment(programEnrollment);
        Long hint = managed.getCurrentBillingTemplateId();
        YearCycles cycles = new YearCycles(cycleFactory.cyclesOf(templateRepository.findAllByProgramId(managed.getProgram().getId()), period.getYear()), hint);
        return cycles.forInstallment(period).orElse(null);
    }

    private ProgramYearBillingTemplate fallbackTemplate(ProgramEnrollment programEnrollment) {
        ProgramEnrollment managed = managedProgramEnrollment(programEnrollment);
        if (managed.getCurrentBillingTemplateId() != null) {
            return templateRepository.getReferenceById(managed.getCurrentBillingTemplateId());
        }
        return managed.getProgramCohort() != null && managed.getProgramCohort().getTemplateId() != null ? templateRepository.getReferenceById(managed.getProgramCohort().getTemplateId()) : null;
    }

    private ProgramEnrollment managedProgramEnrollment(ProgramEnrollment programEnrollment) {
        return programEnrollmentFinder.find(programEnrollment.getId());
    }

    private long recurringFeeInvoicesGeneratedInTerm(CourseEnrollmentBilling enrollment) {
        return invoiceRepository.findByCourseEnrollmentIdOrderByPeriod(enrollment.id()).stream()
                .filter(i -> i.getFeeType() == FeeType.MONTHLY_INSTALLMENT && !i.getPrimaryLine().getChargeKeyReleased())
                .filter(i -> enrollment.termContains(i.getPeriod()))
                .count();
    }
}
