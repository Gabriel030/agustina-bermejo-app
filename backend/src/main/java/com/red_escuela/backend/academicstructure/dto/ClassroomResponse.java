package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.entity.Classroom;

public record ClassroomResponse(
        Long id,
        String name,
        Integer capacity,
        String status,
        Integer activeSectionCount,
        Integer minimumCapacity
) {
    public static ClassroomResponse from(Classroom c) {
        return from(c, 0, null);
    }

    public static ClassroomResponse from(Classroom c, int activeSectionCount, Integer minimumCapacity) {
        return new ClassroomResponse(c.getId(), c.getName(), c.getCapacity(), c.getStatus().name(), activeSectionCount, minimumCapacity);
    }
}
