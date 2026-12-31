package com.red_escuela.backend.enrollment.usecase.waitlist;

import com.red_escuela.backend.enrollment.dto.ProgramWaitlistSummaryResponse;
import com.red_escuela.backend.enrollment.service.ProgramWaitlistSummaryReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetProgramWaitlistSummaryService implements GetProgramWaitlistSummaryUseCase {

    private final ProgramWaitlistSummaryReader summaryReader;

    public GetProgramWaitlistSummaryService(ProgramWaitlistSummaryReader summaryReader) {
        this.summaryReader = summaryReader;
    }

    @Override
    public ProgramWaitlistSummaryResponse get(Long programId) {
        return summaryReader.read(programId);
    }
}
