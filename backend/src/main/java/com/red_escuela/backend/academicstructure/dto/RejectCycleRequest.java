package com.red_escuela.backend.academicstructure.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectCycleRequest(@NotBlank @Size(min = 10, max = 500) String reason) {}
