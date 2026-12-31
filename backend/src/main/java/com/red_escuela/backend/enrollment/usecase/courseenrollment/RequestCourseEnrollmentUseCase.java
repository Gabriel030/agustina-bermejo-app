package com.red_escuela.backend.enrollment.usecase.courseenrollment;

import com.red_escuela.backend.enrollment.dto.CourseEnrollmentApplicationResponse;
import com.red_escuela.backend.enrollment.dto.CourseTransferReceiptForm;
import com.red_escuela.backend.enrollment.dto.CreateCourseEnrollmentRequest;

public interface RequestCourseEnrollmentUseCase {

    CourseEnrollmentApplicationResponse request(Long studentId, CreateCourseEnrollmentRequest request,
                                                CourseTransferReceiptForm form, String idempotencyKey);
}
