package com.red_escuela.backend.attendance.usecase.reinstatement;

import com.red_escuela.backend.attendance.dto.ReinstatementResponse;
import com.red_escuela.backend.attendance.specialist.EnrollmentReinstater;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReinstateEnrollmentService implements ReinstateEnrollmentUseCase {
    private final EnrollmentReinstater reinstater;

    public ReinstateEnrollmentService(EnrollmentReinstater reinstater) {
        this.reinstater = reinstater;
    }

    @Override
    public ReinstatementResponse reinstateEnrollment(ReinstateEnrollmentCommand command) {
        return reinstater.reinstate(command.enrollmentId(), command.reason());
    }
}
