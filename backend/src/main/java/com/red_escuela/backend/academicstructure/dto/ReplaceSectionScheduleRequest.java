package com.red_escuela.backend.academicstructure.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ReplaceSectionScheduleRequest(@NotNull @Valid List<ScheduleSlotRequest> slots) {}
