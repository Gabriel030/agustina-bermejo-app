package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.CreateProspectTaskRequest;

public record CreateProspectTaskCommand(Long studentId, CreateProspectTaskRequest request) {
}
