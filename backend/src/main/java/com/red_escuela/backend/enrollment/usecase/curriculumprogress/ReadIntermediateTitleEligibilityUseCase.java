package com.red_escuela.backend.enrollment.usecase.curriculumprogress;

import com.red_escuela.backend.enrollment.dto.IntermediateTitleEligibilityResponse;

public interface ReadIntermediateTitleEligibilityUseCase {
    IntermediateTitleEligibilityResponse readIntermediateTitleEligibility(Long programEnrollmentId);
}
