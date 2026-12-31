package com.red_escuela.backend.billing.courseupfront.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record CourseUpfrontTermsResponse(boolean required, String version, String text,
                                         @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime acceptedAt) {
}
