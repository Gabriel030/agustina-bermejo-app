package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.StartProspectApplicationRequest;

public record StartProspectApplicationCommand(Long studentId, StartProspectApplicationRequest request) {
}
