package com.red_escuela.backend.enrollment.usecase.curriculumprogress;

import com.red_escuela.backend.enrollment.service.IntermediateTitleEligibilityReader;
import com.red_escuela.backend.enrollment.dto.IntermediateTitleEligibilityResponse;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReadIntermediateTitleEligibilityService implements ReadIntermediateTitleEligibilityUseCase {

    private final IntermediateTitleEligibilityReader reader;

    public ReadIntermediateTitleEligibilityService(IntermediateTitleEligibilityReader reader) {
        this.reader = reader;
    }

    @Override
    public IntermediateTitleEligibilityResponse readIntermediateTitleEligibility(Long programEnrollmentId) {
        return IntermediateTitleEligibilityResponse.from(reader.read(programEnrollmentId));
    }
}
