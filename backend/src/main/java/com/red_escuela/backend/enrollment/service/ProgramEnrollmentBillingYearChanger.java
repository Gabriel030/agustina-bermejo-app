package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.api.EnrollmentBillingTemplateChangePort;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import org.springframework.stereotype.Service;

@Service
public class ProgramEnrollmentBillingYearChanger {

    private final EnrollmentBillingTemplateChangePort billingTemplateChangePort;
    private final ProgramEnrollmentService programEnrollmentService;

    public ProgramEnrollmentBillingYearChanger(EnrollmentBillingTemplateChangePort billingTemplateChangePort, ProgramEnrollmentService programEnrollmentService) {
        this.billingTemplateChangePort = billingTemplateChangePort;
        this.programEnrollmentService = programEnrollmentService;
    }

    public ProgramEnrollment change(Long programEnrollmentId, Long newTemplateId) {
        billingTemplateChangePort.changeBillingTemplate(programEnrollmentId, newTemplateId);
        return programEnrollmentService.get(programEnrollmentId);
    }
}
