package com.red_escuela.backend.academicrecord.usecase;

import com.red_escuela.backend.academicrecord.dto.StudentEvaluationDatesResponse;

public interface ListMyCourseEnrollmentEvaluationDatesUseCase {
    StudentEvaluationDatesResponse list(Long studentId, Long enrollmentId);
}
