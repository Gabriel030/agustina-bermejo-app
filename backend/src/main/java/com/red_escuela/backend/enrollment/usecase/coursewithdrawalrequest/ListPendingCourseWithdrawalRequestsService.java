package com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest;

import com.red_escuela.backend.enrollment.service.CourseWithdrawalRequestReader;
import com.red_escuela.backend.enrollment.dto.CourseWithdrawalRequestResponse;

import java.util.List;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListPendingCourseWithdrawalRequestsService implements ListPendingCourseWithdrawalRequestsUseCase {

    private final CourseWithdrawalRequestReader reader;

    public ListPendingCourseWithdrawalRequestsService(CourseWithdrawalRequestReader reader) {
        this.reader = reader;
    }

    @Override
    public List<CourseWithdrawalRequestResponse> listPendingCourseWithdrawalRequests(Long courseId) {
        return reader.pending(courseId);
    }
}
