package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.shared.module.ProgramEnrollmentNonpaymentWithdrawalPort;
import org.springframework.stereotype.Component;

@Component
public class ProgramEnrollmentNonpaymentWithdrawalPortAdapter implements ProgramEnrollmentNonpaymentWithdrawalPort {

    private final ProgramEnrollmentService programEnrollmentService;

    public ProgramEnrollmentNonpaymentWithdrawalPortAdapter(ProgramEnrollmentService programEnrollmentService) {
        this.programEnrollmentService = programEnrollmentService;
    }

    @Override
    public void withdrawForNonpayment(Long programEnrollmentId) {
        programEnrollmentService.withdrawForNonpayment(programEnrollmentId);
    }
}
