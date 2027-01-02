package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UpdateCourseWebContentRequest(
        @Schema(nullable = true) @Size(max = 160) String tagline,
        @Schema(nullable = true) @Size(max = 80) @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$") String slug,
        boolean featured,
        boolean showSeats,
        @Schema(nullable = true) @Size(max = 2000) String howItIsStudied,
        @Schema(nullable = true) @Size(max = 500) String practicePlaces,
        @Schema(nullable = true) @Size(max = 500) String planNote,
        @NotNull @Size(max = 20) List<@NotNull @Valid CourseWebFaqDto> faqs,
        @NotNull @Size(max = 4) List<@NotNull @Valid CourseWebBlockDto> sections) {
}
