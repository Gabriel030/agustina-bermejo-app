package com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest;

import com.red_escuela.backend.enrollment.dto.WithdrawEnrollmentRequest;

public interface ConfirmCourseWithdrawalRequestUseCase {
    void confirmCourseWithdrawalRequest(Long requestId, WithdrawEnrollmentRequest request);
}
