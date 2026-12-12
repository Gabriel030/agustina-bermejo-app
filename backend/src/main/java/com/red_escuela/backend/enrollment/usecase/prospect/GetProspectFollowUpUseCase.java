package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectFollowUpResponse;

public interface GetProspectFollowUpUseCase {
    ProspectFollowUpResponse getProspectFollowUp(Long studentId);
}
