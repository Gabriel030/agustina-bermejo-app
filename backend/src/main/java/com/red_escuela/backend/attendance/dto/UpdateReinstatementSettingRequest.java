package com.red_escuela.backend.attendance.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateReinstatementSettingRequest(@NotNull @Min(1) Integer maxPerStudentAndCycle) {
}
