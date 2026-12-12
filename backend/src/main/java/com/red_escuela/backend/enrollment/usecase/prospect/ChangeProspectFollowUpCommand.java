package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.ChangeProspectFollowUpRequest;

public record ChangeProspectFollowUpCommand(Long studentId, ChangeProspectFollowUpRequest request) {
}
