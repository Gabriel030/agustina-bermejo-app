package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.api.AdmissionInvoiceViewPort;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProgramApplicationAdmissionFeeGuard {

    private final ProgramEnrollmentApplicationRepository applicationRepository;
    private final AdmissionInvoiceViewPort viewPort;

    public ProgramApplicationAdmissionFeeGuard(ProgramEnrollmentApplicationRepository applicationRepository, AdmissionInvoiceViewPort viewPort) {
        this.applicationRepository = applicationRepository;
        this.viewPort = viewPort;
    }

    @Transactional(readOnly = true)
    public boolean hasApprovedWithUnpaidAdmissionInvoice(Long studentId, Long programId) {
        return viewPort.anyInvoiceUnpaid(applicationRepository.findAdmissionInvoiceIdsOfApproved(studentId, programId));
    }
}
