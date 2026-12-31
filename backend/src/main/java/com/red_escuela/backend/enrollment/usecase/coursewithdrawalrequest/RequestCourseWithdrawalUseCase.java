package com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest;

import com.red_escuela.backend.enrollment.dto.MyCourseWithdrawalRequestResponse;

public interface RequestCourseWithdrawalUseCase {
    MyCourseWithdrawalRequestResponse requestCourseWithdrawal(Long studentId, Long courseEnrollmentId, String reason);
}
