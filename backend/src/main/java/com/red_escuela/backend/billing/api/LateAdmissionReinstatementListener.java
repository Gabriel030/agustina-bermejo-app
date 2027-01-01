package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.account.domain.StudentCurrentAccount;
import com.red_escuela.backend.billing.account.service.StudentCurrentAccountService;
import com.red_escuela.backend.billing.events.PaymentApprovedEvent;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.academicstructure.api.ProgramCohortFinder;
import com.red_escuela.backend.academicstructure.api.ProgramCohortView;
import com.red_escuela.backend.billing.configuration.service.BillingConfigurationReader;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingRequest;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingResult;
import com.red_escuela.backend.billing.invoice.service.InvoiceIssuingRequestFactory;
import com.red_escuela.backend.billing.invoice.service.InvoiceIssuingService;
import com.red_escuela.backend.billing.service.ProgramYearBillingTemplateService;
import com.red_escuela.backend.billing.invoice.service.InvoiceCreditAccessService;
import com.red_escuela.backend.enrollment.api.AdmissionApplicationReinstatement;
import com.red_escuela.backend.enrollment.api.AdmissionApplicationReinstatement.ExpiredAdmission;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.module.BillingMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Component
public class LateAdmissionReinstatementListener {
    private static final Logger log = LoggerFactory.getLogger(LateAdmissionReinstatementListener.class);

    private final AdmissionApplicationReinstatement applications;
    private final InvoiceCreditAccessService invoiceAccess;
    private final StudentCurrentAccountService accountService;
    private final InvoiceIssuingService invoiceIssuingService;
    private final BillingConfigurationReader configurationReader;
    private final ProgramYearBillingTemplateService templateService;
    private final ProgramCohortFinder cohortFinder;
    private final Clock clock;

    public LateAdmissionReinstatementListener(AdmissionApplicationReinstatement applications, InvoiceCreditAccessService invoiceAccess,
                                      StudentCurrentAccountService accountService, InvoiceIssuingService invoiceIssuingService,
                                              BillingConfigurationReader configurationReader, ProgramYearBillingTemplateService templateService,
                                              ProgramCohortFinder cohortFinder, Clock clock) {
        this.applications = applications;
        this.invoiceAccess = invoiceAccess;
        this.accountService = accountService;
        this.invoiceIssuingService = invoiceIssuingService;
        this.configurationReader = configurationReader;
        this.templateService = templateService;
        this.cohortFinder = cohortFinder;
        this.clock = clock;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @ApplicationModuleListener
    public void reinstateAdmissionsPaidOnTime(PaymentApprovedEvent event) {
        StudentCurrentAccount account = accountService.findStudentCurrentAccountById(event.studentCurrentAccountId()).orElseThrow();
        List<ExpiredAdmission> candidates = applications.findExpiredAdmissionsPayableOn(account.getStudentId(), event.paidOn());
        candidates.forEach(admission -> reinstate(admission, event));
    }

    private void reinstate(ExpiredAdmission admission, PaymentApprovedEvent event) {
        if (!applications.lockIfStillExpired(admission.applicationId())) {
            return;
        }
        StudentCurrentAccount account = accountService.lockStudentCurrentAccount(event.studentCurrentAccountId());
        Invoice cancelled = invoiceAccess.lockInvoice(admission.cancelledInvoiceId()).orElseThrow();
        NonNegativeMoney due = cancelled.getAmounts().total();
        NonNegativeMoney credit = accountService.creditAvailableForAllocation(account);
        if (due.value().isGreaterThan(event.amount().value()) || due.value().isGreaterThan(credit.value())) {
            log.info("El cobro en término no alcanza para reponer la admisión: solicitud={}, pago={}", admission.applicationId(), event.paymentId());
            return;
        }
        Invoice reissued = reissue(admission, cancelled.getIssueDate());
        applications.reopen(admission.applicationId(), reissued.getId());
        log.info("Admisión repuesta por cobro en término: solicitud={}, facturaAnulada={}, facturaNueva={}, pago={}",
                admission.applicationId(), cancelled.getId(), reissued.getId(), event.paymentId());
    }

    private Invoice reissue(ExpiredAdmission admission, LocalDate pricingDate) {
        LocalDate today = LocalDate.now(clock);
        ProgramCohortView cohort = cohortFinder.findViewOrThrow(admission.programCohortId());
        ProgramYearBillingTemplate template = templateService.findOrThrow(cohort.templateId());
        InvoiceIssuingRequest request = InvoiceIssuingRequestFactory.createProgramAdmissionRequest(admission.studentId(), admission.programId(), cohort, template,
                configurationReader.requireYearTermsEffectiveOn(template.programId(), template.termId(), today), today).pricedOn(pricingDate);
        if (invoiceIssuingService.issueInvoiceInCallerTransaction(request) instanceof InvoiceIssuingResult.InvoiceIssued issued) {
            return issued.invoice();
        }
        throw new IllegalStateException("The admission invoice could not be reissued for application " + admission.applicationId());
    }
}
