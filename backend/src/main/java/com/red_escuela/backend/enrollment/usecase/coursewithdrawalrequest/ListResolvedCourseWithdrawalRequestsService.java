package com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest;

import com.red_escuela.backend.enrollment.service.CourseWithdrawalRequestReader;
import com.red_escuela.backend.enrollment.dto.CourseWithdrawalRequestResponse;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListResolvedCourseWithdrawalRequestsService implements ListResolvedCourseWithdrawalRequestsUseCase {

    private final CourseWithdrawalRequestReader reader;

    public ListResolvedCourseWithdrawalRequestsService(CourseWithdrawalRequestReader reader) {
        this.reader = reader;
    }

    @Override
    public PageResponse<CourseWithdrawalRequestResponse> listResolvedCourseWithdrawalRequests(int page, int size) {
        return reader.resolved(page, size);
    }
}
