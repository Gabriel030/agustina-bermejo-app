package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.dto.OfferingPriceStatusResponse;

public interface GetOfferingPriceStatusUseCase {
    boolean requiresApproval();

    OfferingPriceStatusResponse ofCourse(Long courseId);

    OfferingPriceStatusResponse ofProgram(Long programId);
}
