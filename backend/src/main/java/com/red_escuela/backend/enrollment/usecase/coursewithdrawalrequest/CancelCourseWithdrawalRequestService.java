package com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest;

import com.red_escuela.backend.enrollment.service.OwnCourseWithdrawalRequestTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CancelCourseWithdrawalRequestService implements CancelCourseWithdrawalRequestUseCase {

    private final OwnCourseWithdrawalRequestTransaction transaction;

    public CancelCourseWithdrawalRequestService(OwnCourseWithdrawalRequestTransaction transaction) {
        this.transaction = transaction;
    }

    @Override
    public void cancelCourseWithdrawalRequest(Long studentId, Long requestId) {
        transaction.cancel(studentId, requestId);
    }
}
