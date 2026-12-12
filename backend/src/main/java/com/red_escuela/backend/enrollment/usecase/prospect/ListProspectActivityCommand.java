package com.red_escuela.backend.enrollment.usecase.prospect;

public record ListProspectActivityCommand(Long studentId, int page, int size) {
}
