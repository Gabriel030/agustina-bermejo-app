package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ProspectFollowUpResponse;

public interface ChangeProspectFollowUpUseCase {
    ProspectFollowUpResponse changeProspectFollowUp(ChangeProspectFollowUpCommand command);
}
