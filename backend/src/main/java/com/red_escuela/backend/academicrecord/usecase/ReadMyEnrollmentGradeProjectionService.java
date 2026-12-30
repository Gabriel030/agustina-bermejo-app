package com.red_escuela.backend.academicrecord.usecase;

import com.red_escuela.backend.academicrecord.dto.StudentGradeProjectionResponse;
import com.red_escuela.backend.academicrecord.specialist.AcademicRecordEnrollmentOwnershipChecker;
import com.red_escuela.backend.academicrecord.specialist.AcademicRecordGradeProjectionFinder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReadMyEnrollmentGradeProjectionService implements ReadMyEnrollmentGradeProjectionUseCase {

    private final AcademicRecordEnrollmentOwnershipChecker enrollmentOwnership;
    private final AcademicRecordGradeProjectionFinder projectionFinder;

    public ReadMyEnrollmentGradeProjectionService(
            AcademicRecordEnrollmentOwnershipChecker enrollmentOwnership,
            AcademicRecordGradeProjectionFinder projectionFinder) {
        this.enrollmentOwnership = enrollmentOwnership;
        this.projectionFinder = projectionFinder;
    }

    @Override
    public StudentGradeProjectionResponse readMyEnrollmentGradeProjection(Long studentId, Long enrollmentId) {
        enrollmentOwnership.requireProgramEnrollmentOf(enrollmentId, studentId);
        return projectionFinder.findOfProgramEnrollment(enrollmentId);
    }
}
