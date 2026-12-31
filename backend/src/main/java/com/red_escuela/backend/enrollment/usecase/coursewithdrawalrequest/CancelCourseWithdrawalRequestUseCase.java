package com.red_escuela.backend.enrollment.usecase.coursewithdrawalrequest;

public interface CancelCourseWithdrawalRequestUseCase {
    void cancelCourseWithdrawalRequest(Long studentId, Long requestId);
}
