package com.red_escuela.backend.billing.invoice.service;

import com.red_escuela.backend.academicstructure.api.ProgramCohortFinder;
import com.red_escuela.backend.academicstructure.api.ProgramCohortView;
import com.red_escuela.backend.billing.configuration.service.BillingConfigurationReader;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.service.ProgramYearBillingTemplateService;
import com.red_escuela.backend.billing.exception.ChargeRejectedException;
import com.red_escuela.backend.billing.exception.DuplicateChargeException;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

@Service
public class ProgramAdmissionInvoiceIssuer {
    private final InvoiceIssuingService invoiceIssuingService;
    private final BillingConfigurationReader configurationReader;
    private final ProgramYearBillingTemplateService templateService;
    private final ProgramCohortFinder cohortFinder;
    private final Clock clock;

    public ProgramAdmissionInvoiceIssuer(InvoiceIssuingService invoiceIssuingService, BillingConfigurationReader configurationReader, ProgramYearBillingTemplateService templateService,
                                         ProgramCohortFinder cohortFinder, Clock clock) {
        this.templateService = templateService;
        this.configurationReader = configurationReader;
        this.invoiceIssuingService = invoiceIssuingService;
        this.cohortFinder = cohortFinder;
        this.clock = clock;
    }

    @Transactional
    public Invoice issueAdmissionInvoice(Long studentId, Long programId, Long programCohortId) {
        ProgramCohortView cohort = cohortFinder.findViewOrThrow(programCohortId);
        if (cohort.templateId() == null) {
            return null;
        }
        ProgramYearBillingTemplate template = templateService.findOrThrow(cohort.templateId());
        return switch (invoiceIssuingService.issueInvoiceInCallerTransaction(
                InvoiceIssuingRequestFactory.createProgramAdmissionRequest(studentId, programId, cohort, template,
                        configurationReader.requireYearTermsEffectiveOn(template.programId(), template.termId(), LocalDate.now(clock)), LocalDate.now(clock)))) {
            case InvoiceIssuingResult.InvoiceIssued issued -> issued.invoice();
            case InvoiceIssuingResult.InvoiceAlreadyIssued existing -> throw new DuplicateChargeException("admission");
            case InvoiceIssuingResult.InvoiceIssuingRejected rejected -> throw new ChargeRejectedException(rejected.evaluationResult());
        };
    }
}
