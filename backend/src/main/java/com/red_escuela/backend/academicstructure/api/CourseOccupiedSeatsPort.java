package com.red_escuela.backend.academicstructure.api;

import java.util.Collection;
import java.util.Map;

public interface CourseOccupiedSeatsPort {
    Map<Long, Long> countOccupiedSeatsByEdition(Collection<Long> editionIds);
}
