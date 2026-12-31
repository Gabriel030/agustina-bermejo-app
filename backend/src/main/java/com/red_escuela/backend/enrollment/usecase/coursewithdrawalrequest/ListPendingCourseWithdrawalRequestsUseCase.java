package com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest;

import com.red_escuela.backend.enrollment.dto.CourseWithdrawalRequestResponse;

import java.util.List;

public interface ListPendingCourseWithdrawalRequestsUseCase {
    List<CourseWithdrawalRequestResponse> listPendingCourseWithdrawalRequests(Long courseId);
}
