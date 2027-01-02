package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.entity.CourseWebBlockKey;
import jakarta.validation.constraints.NotNull;

public record CourseWebBlockDto(
        @NotNull CourseWebBlockKey key,
        boolean visible) {
}
