package com.red_escuela.backend.enrollment.usecase.courseenrollment;

import com.red_escuela.backend.enrollment.dto.MyCourseEnrollmentResponse;
import com.red_escuela.backend.enrollment.service.MyCourseEnrollmentListingService;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListMyCourseEnrollmentsService implements ListMyCourseEnrollmentsUseCase {

    private final MyCourseEnrollmentListingService myCourseEnrollmentListingService;

    public ListMyCourseEnrollmentsService(MyCourseEnrollmentListingService myCourseEnrollmentListingService) {
        this.myCourseEnrollmentListingService = myCourseEnrollmentListingService;
    }

    @Override
    public List<MyCourseEnrollmentResponse> list(Long studentId) {
        return myCourseEnrollmentListingService.listCourseEnrollmentsWithEditionDates(studentId);
    }
}
