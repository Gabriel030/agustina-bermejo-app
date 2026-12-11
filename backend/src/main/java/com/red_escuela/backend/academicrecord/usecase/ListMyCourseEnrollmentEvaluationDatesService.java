package com.red_escuela.backend.academicrecord.usecase;

import com.red_escuela.backend.academicrecord.dto.StudentEvaluationDatesResponse;
import com.red_escuela.backend.academicrecord.specialist.AcademicRecordEnrollmentOwnershipChecker;
import com.red_escuela.backend.academicrecord.specialist.AcademicRecordEvaluationDatesFinder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListMyCourseEnrollmentEvaluationDatesService implements ListMyCourseEnrollmentEvaluationDatesUseCase {

    private final AcademicRecordEnrollmentOwnershipChecker enrollmentOwnership;
    private final AcademicRecordEvaluationDatesFinder datesFinder;

    public ListMyCourseEnrollmentEvaluationDatesService(
            AcademicRecordEnrollmentOwnershipChecker enrollmentOwnership, AcademicRecordEvaluationDatesFinder datesFinder) {
        this.enrollmentOwnership = enrollmentOwnership;
        this.datesFinder = datesFinder;
    }

    @Override
    public StudentEvaluationDatesResponse list(Long studentId, Long enrollmentId) {
        Long sectionId = enrollmentOwnership.requireLiveCourseSectionIdOf(enrollmentId, studentId);
        return datesFinder.findOfCourseSection(sectionId);
    }
}
