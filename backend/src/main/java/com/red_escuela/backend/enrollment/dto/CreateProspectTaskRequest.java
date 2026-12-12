package com.red_escuela.backend.enrollment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateProspectTaskRequest(
        @NotBlank @Size(max = 300) String description,
        @NotNull LocalDate dueDate,
        Long assignedPersonId) {
}
