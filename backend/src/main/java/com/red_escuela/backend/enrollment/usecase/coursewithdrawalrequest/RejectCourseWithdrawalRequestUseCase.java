package com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest;

public interface RejectCourseWithdrawalRequestUseCase {
    void rejectCourseWithdrawalRequest(Long requestId, String reason);
}
