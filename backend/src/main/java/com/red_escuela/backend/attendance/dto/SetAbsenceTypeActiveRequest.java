package com.red_escuela.backend.attendance.dto;

import jakarta.validation.constraints.NotNull;

public record SetAbsenceTypeActiveRequest(@NotNull Boolean active) {
}
