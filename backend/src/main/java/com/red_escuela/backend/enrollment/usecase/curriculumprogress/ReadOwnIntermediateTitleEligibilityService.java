package com.red_escuela.backend.enrollment.usecase.curriculumprogress;

import com.red_escuela.backend.enrollment.service.IntermediateTitleEligibilityReader;
import com.red_escuela.backend.enrollment.dto.IntermediateTitleEligibilityResponse;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReadOwnIntermediateTitleEligibilityService implements ReadOwnIntermediateTitleEligibilityUseCase {

    private final IntermediateTitleEligibilityReader reader;

    public ReadOwnIntermediateTitleEligibilityService(IntermediateTitleEligibilityReader reader) {
        this.reader = reader;
    }

    @Override
    public IntermediateTitleEligibilityResponse readOwnIntermediateTitleEligibility(Long studentId,
                                                                                    Long programEnrollmentId) {
        return IntermediateTitleEligibilityResponse.from(reader.readOwn(studentId, programEnrollmentId));
    }
}
