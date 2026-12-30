package com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest;

import com.red_escuela.backend.enrollment.service.CourseWithdrawalRequestDecisionTransaction;
import com.red_escuela.backend.enrollment.dto.WithdrawEnrollmentRequest;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ConfirmCourseWithdrawalRequestService implements ConfirmCourseWithdrawalRequestUseCase {

    private final CourseWithdrawalRequestDecisionTransaction transaction;

    public ConfirmCourseWithdrawalRequestService(CourseWithdrawalRequestDecisionTransaction transaction) {
        this.transaction = transaction;
    }

    @Override
    public void confirmCourseWithdrawalRequest(Long requestId, WithdrawEnrollmentRequest request) {
        transaction.confirm(requestId, request);
    }
}
