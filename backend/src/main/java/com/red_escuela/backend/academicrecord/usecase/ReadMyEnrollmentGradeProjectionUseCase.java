package com.red_escuela.backend.academicrecord.usecase;

import com.red_escuela.backend.academicrecord.dto.StudentGradeProjectionResponse;

public interface ReadMyEnrollmentGradeProjectionUseCase {

    StudentGradeProjectionResponse readMyEnrollmentGradeProjection(Long studentId, Long enrollmentId);
}
