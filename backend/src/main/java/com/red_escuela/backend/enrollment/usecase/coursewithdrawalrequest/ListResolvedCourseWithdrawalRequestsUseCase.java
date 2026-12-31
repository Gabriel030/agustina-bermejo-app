package com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest;

import com.red_escuela.backend.enrollment.dto.CourseWithdrawalRequestResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;

public interface ListResolvedCourseWithdrawalRequestsUseCase {
    PageResponse<CourseWithdrawalRequestResponse> listResolvedCourseWithdrawalRequests(int page, int size);
}
