package com.red_escuela.backend.academicstructure.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record CourseOpenEditionResponse(Long id, LocalDate startDate, LocalDate endDate,
                                        LocalDateTime registrationStart, LocalDateTime registrationEnd,
                                        String teachingMode, boolean full) {
}
