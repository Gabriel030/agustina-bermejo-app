package com.red_escuela.backend.academicrecord.usecase;

import com.red_escuela.backend.academicrecord.dto.StudentEvaluationDatesResponse;
import com.red_escuela.backend.academicrecord.specialist.AcademicRecordEnrollmentOwnershipChecker;
import com.red_escuela.backend.academicrecord.specialist.AcademicRecordEvaluationDatesFinder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListMyEnrollmentEvaluationDatesService implements ListMyEnrollmentEvaluationDatesUseCase {

    private final AcademicRecordEnrollmentOwnershipChecker enrollmentOwnership;
    private final AcademicRecordEvaluationDatesFinder datesFinder;

    public ListMyEnrollmentEvaluationDatesService(
            AcademicRecordEnrollmentOwnershipChecker enrollmentOwnership, AcademicRecordEvaluationDatesFinder datesFinder) {
        this.enrollmentOwnership = enrollmentOwnership;
        this.datesFinder = datesFinder;
    }

    @Override
    public StudentEvaluationDatesResponse list(Long studentId, Long enrollmentId) {
        Long sectionId = enrollmentOwnership.requireLiveProgramSectionIdOf(enrollmentId, studentId);
        return datesFinder.findOfProgramSection(sectionId);
    }
}
