package com.red_escuela.backend.enrollment.usecase.waitlist;

import com.red_escuela.backend.enrollment.dto.ProgramWaitlistSummaryResponse;

public interface GetProgramWaitlistSummaryUseCase {
    ProgramWaitlistSummaryResponse get(Long programId);
}
