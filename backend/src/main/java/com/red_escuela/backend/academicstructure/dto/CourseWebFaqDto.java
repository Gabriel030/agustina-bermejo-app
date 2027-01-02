package com.red_escuela.backend.academicstructure.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CourseWebFaqDto(
        @NotBlank @Size(max = 200) String question,
        @NotBlank @Size(max = 1000) String answer) {
}
