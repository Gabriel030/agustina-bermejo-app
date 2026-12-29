package com.red_escuela.backend.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RevertAttendanceJustificationDecisionRequest(@NotBlank @Size(max = 500) String reason) {
}
