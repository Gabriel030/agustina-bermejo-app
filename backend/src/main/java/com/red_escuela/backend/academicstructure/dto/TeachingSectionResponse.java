package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

public record TeachingSectionResponse(Long id, String type, String subjectName, String sectionName,
                                      LocalDateTime termStartDate, LocalDateTime termEndDate,
                                      @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String code,
                                      @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String instructorRole,
                                      @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String offeringName,
                                      @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) List<TeachingSectionSlotResponse> slots,
                                      @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) long studentCount,
                                      @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) long repeatingStudentCount,
                                      @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) boolean closed) {
}
