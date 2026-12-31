package com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest;

import com.red_escuela.backend.enrollment.service.CourseWithdrawalRequestDecisionTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RejectCourseWithdrawalRequestService implements RejectCourseWithdrawalRequestUseCase {

    private final CourseWithdrawalRequestDecisionTransaction transaction;

    public RejectCourseWithdrawalRequestService(CourseWithdrawalRequestDecisionTransaction transaction) {
        this.transaction = transaction;
    }

    @Override
    public void rejectCourseWithdrawalRequest(Long requestId, String reason) {
        transaction.reject(requestId, reason);
    }
}
