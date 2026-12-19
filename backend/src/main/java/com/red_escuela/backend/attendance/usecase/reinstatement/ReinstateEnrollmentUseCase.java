package com.red_escuela.backend.attendance.usecase.reinstatement;

import com.red_escuela.backend.attendance.dto.ReinstatementResponse;

public interface ReinstateEnrollmentUseCase {
    ReinstatementResponse reinstateEnrollment(ReinstateEnrollmentCommand command);
}
