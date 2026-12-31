package com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest;

import com.red_escuela.backend.enrollment.service.OwnCourseWithdrawalRequestTransaction;
import com.red_escuela.backend.enrollment.dto.MyCourseWithdrawalRequestResponse;

import java.util.List;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListOwnCourseWithdrawalRequestsService implements ListOwnCourseWithdrawalRequestsUseCase {

    private final OwnCourseWithdrawalRequestTransaction transaction;

    public ListOwnCourseWithdrawalRequestsService(OwnCourseWithdrawalRequestTransaction transaction) {
        this.transaction = transaction;
    }

    @Override
    public List<MyCourseWithdrawalRequestResponse> listOwnCourseWithdrawalRequests(Long studentId, Long courseEnrollmentId) {
        return transaction.list(studentId, courseEnrollmentId);
    }
}
