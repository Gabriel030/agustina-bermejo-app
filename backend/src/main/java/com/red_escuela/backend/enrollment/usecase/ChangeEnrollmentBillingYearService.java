package com.red_escuela.backend.enrollment.usecase;

import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentResponse;
import com.red_escuela.backend.enrollment.service.ProgramEnrollmentBillingYearChanger;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeEnrollmentBillingYearService implements ChangeEnrollmentBillingYear {

    private final ProgramEnrollmentBillingYearChanger billingYearChanger;

    public ChangeEnrollmentBillingYearService(ProgramEnrollmentBillingYearChanger billingYearChanger) {
        this.billingYearChanger = billingYearChanger;
    }

    @Override
    public ProgramEnrollmentResponse change(Long programEnrollmentId, Long newTemplateId) {
        return ProgramEnrollmentResponse.from(billingYearChanger.change(programEnrollmentId, newTemplateId));
    }
}
