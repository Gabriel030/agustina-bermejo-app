package com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest;

import com.red_escuela.backend.enrollment.dto.MyCourseWithdrawalRequestResponse;

import java.util.List;

public interface ListOwnCourseWithdrawalRequestsUseCase {
    List<MyCourseWithdrawalRequestResponse> listOwnCourseWithdrawalRequests(Long studentId, Long courseEnrollmentId);
}
