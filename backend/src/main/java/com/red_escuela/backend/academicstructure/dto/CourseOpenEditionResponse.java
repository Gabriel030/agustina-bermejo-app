package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record CourseOpenEditionResponse(Long id, @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate startDate,
                                        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDate endDate,
                                        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime registrationStart,
                                        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime registrationEnd,
                                        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String teachingMode, boolean full,
                                        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer availableSeats) {
}
