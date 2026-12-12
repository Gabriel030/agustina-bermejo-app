package com.red_escuela.backend.enrollment.api;

public interface EnrollmentBillingTemplateChangePort {

    void changeBillingTemplate(Long programEnrollmentId, Long newTemplateId);
}
