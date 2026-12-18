package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.entity.Classroom;
import io.swagger.v3.oas.annotations.media.Schema;

public record ClassroomResponse(
        Long id,
        String name,
        Integer capacity,
        String status,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer activeSectionCount,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer minimumCapacity
) {
    public static ClassroomResponse from(Classroom c) {
        return from(c, 0, null);
    }

    public static ClassroomResponse from(Classroom c, int activeSectionCount, Integer minimumCapacity) {
        return new ClassroomResponse(c.getId(), c.getName(), c.getCapacity(), c.getStatus().name(), activeSectionCount, minimumCapacity);
    }
}
