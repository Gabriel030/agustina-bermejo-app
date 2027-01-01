package com.red_escuela.backend.attendance.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record CoveringAttendanceRequest(@NotNull LocalDate classDate, @NotEmpty List<@Valid AttendanceEntry> entries) {
}
