package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.RegisterProspectContactRequest;

public record RegisterProspectContactCommand(Long studentId, RegisterProspectContactRequest request) {
}
