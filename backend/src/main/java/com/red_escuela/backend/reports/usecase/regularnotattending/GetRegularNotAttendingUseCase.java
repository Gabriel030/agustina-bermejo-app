package com.red_escuela.backend.reports.usecase.regularnotattending;

import com.red_escuela.backend.reports.dto.RegularNotAttendingResponse;

public interface GetRegularNotAttendingUseCase {

    RegularNotAttendingResponse getRegularNotAttending(RegularNotAttendingFilter filter, int page, int size);
}
