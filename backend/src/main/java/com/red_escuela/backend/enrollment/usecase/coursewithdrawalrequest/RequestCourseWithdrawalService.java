package com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest;

import com.red_escuela.backend.enrollment.service.OwnCourseWithdrawalRequestTransaction;
import com.red_escuela.backend.enrollment.dto.MyCourseWithdrawalRequestResponse;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RequestCourseWithdrawalService implements RequestCourseWithdrawalUseCase {

    private final OwnCourseWithdrawalRequestTransaction transaction;

    public RequestCourseWithdrawalService(OwnCourseWithdrawalRequestTransaction transaction) {
        this.transaction = transaction;
    }

    @Override
    public MyCourseWithdrawalRequestResponse requestCourseWithdrawal(Long studentId, Long courseEnrollmentId, String reason) {
        return transaction.request(studentId, courseEnrollmentId, reason);
    }
}
