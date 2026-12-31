package com.red_escuela.backend.enrollment.api;

import java.time.LocalDate;

public interface CourseAdmissionChargePreviewPort {

    CourseAdmissionChargePreview previewCourseAdmissionCharge(Long studentId, Long courseId, LocalDate courseStart);
}
