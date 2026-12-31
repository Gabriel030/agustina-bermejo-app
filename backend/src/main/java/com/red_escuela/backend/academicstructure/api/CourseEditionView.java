package com.red_escuela.backend.academicstructure.api;

import org.springframework.modulith.NamedInterface;

public record CourseEditionView(Long id, Long courseId, Integer capacity, boolean open) {

    public boolean hasCapacityFor(long occupiedSeats) {
        return capacity == null || occupiedSeats < capacity;
    }
}
