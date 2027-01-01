package com.red_escuela.backend.enrollment.api;

import java.time.LocalDate;
import java.util.Optional;

public interface CourseAgreedPricePort {
    Optional<Long> findCoursePriceVersionIdChargedNow(Long courseId, Long academicOfferingCycleId, LocalDate courseStartDate);
}
