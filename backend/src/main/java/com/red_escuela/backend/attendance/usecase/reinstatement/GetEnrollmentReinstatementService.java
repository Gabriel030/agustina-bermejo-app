package com.red_escuela.backend.attendance.usecase.reinstatement;

import com.red_escuela.backend.attendance.dto.ReinstatementResponse;
import com.red_escuela.backend.attendance.specialist.EnrollmentReinstater;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetEnrollmentReinstatementService implements GetEnrollmentReinstatementUseCase {
    private final EnrollmentReinstater reinstater;

    public GetEnrollmentReinstatementService(EnrollmentReinstater reinstater) {
        this.reinstater = reinstater;
    }

    @Override
    public ReinstatementResponse getEnrollmentReinstatement(Long enrollmentId) {
        return reinstater.find(enrollmentId);
    }
}
