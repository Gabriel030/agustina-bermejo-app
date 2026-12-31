package com.red_escuela.backend.enrollment.usecase.courseenrollment;

import com.red_escuela.backend.enrollment.dto.CourseEnrollmentApplicationResponse;
import com.red_escuela.backend.enrollment.dto.CourseTransferReceiptForm;
import com.red_escuela.backend.enrollment.dto.CreateCourseEnrollmentRequest;
import com.red_escuela.backend.enrollment.service.CourseEnrollmentApplicationService;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RequestCourseEnrollmentService implements RequestCourseEnrollmentUseCase {

    private final CourseEnrollmentApplicationService applicationService;

    public RequestCourseEnrollmentService(CourseEnrollmentApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @Override
    public CourseEnrollmentApplicationResponse request(Long studentId, CreateCourseEnrollmentRequest request,
                                                CourseTransferReceiptForm form, String idempotencyKey) {
        return CourseEnrollmentApplicationResponse.from(
                applicationService.requestWithPayment(studentId, request, form, idempotencyKey));
    }
}
