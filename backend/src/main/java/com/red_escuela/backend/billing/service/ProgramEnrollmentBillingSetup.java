package com.red_escuela.backend.billing.service;

import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentBillingTemplateAssigner;
import com.red_escuela.backend.enrollment.api.ProgramAdmissionFeePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProgramEnrollmentBillingSetup implements ProgramAdmissionFeePort {
    private final ProgramEnrollmentBillingTemplateAssigner templateAssigner;
    private final InvoiceRepository invoiceRepository;

    public ProgramEnrollmentBillingSetup(ProgramEnrollmentBillingTemplateAssigner templateAssigner, InvoiceRepository invoiceRepository) {
        this.templateAssigner = templateAssigner;
        this.invoiceRepository = invoiceRepository;
    }

    @Transactional
    public void assignTemplateIfMissing(Long programEnrollmentId) {
        templateAssigner.assignCohortTemplateIfMissing(programEnrollmentId);
    }

    @Override
    @Transactional
    public void attachAdmissionFee(Long programEnrollmentId, Long admissionInvoiceId) {
        invoiceRepository.findById(admissionInvoiceId).orElseThrow().assignInvoiceToProgramEnrollment(programEnrollmentId);
        assignTemplateIfMissing(programEnrollmentId);
    }
}
