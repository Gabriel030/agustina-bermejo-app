package com.red_escuela.backend.academicstructure.api;

import java.time.LocalDate;

public record CourseEditionPricingView(Long editionId, String courseName, LocalDate startDate) {

    public boolean hasStartedBy(LocalDate date) {
        return startDate != null && !startDate.isAfter(date);
    }
}
