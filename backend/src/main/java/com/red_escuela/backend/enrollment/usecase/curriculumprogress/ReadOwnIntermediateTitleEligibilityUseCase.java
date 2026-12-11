package com.red_escuela.backend.enrollment.usecase.curriculumprogress;

import com.red_escuela.backend.enrollment.dto.IntermediateTitleEligibilityResponse;

public interface ReadOwnIntermediateTitleEligibilityUseCase {
    IntermediateTitleEligibilityResponse readOwnIntermediateTitleEligibility(Long studentId, Long programEnrollmentId);
}
