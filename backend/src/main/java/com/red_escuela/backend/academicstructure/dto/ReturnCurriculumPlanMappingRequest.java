package com.red_escuela.backend.academicstructure.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReturnCurriculumPlanMappingRequest(@NotBlank @Size(max = 1000) String notes) {
}
