package com.red_escuela.backend.academicrecord.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record StudentSearchItemResponse(Long id, String firstName, String lastName, String dni,
                                        @Schema(nullable = true) String file,
                                        boolean withdrawn, List<EnrollmentSummaryResponse> enrollments) {
}
