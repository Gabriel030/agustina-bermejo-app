package com.red_escuela.backend.academicrecord.specialist;

import com.red_escuela.backend.academicrecord.dto.StudentGradeProjectionResponse;
import com.red_escuela.backend.evaluation.api.GradeProjectionFinder;
import org.springframework.stereotype.Service;

@Service
public class AcademicRecordGradeProjectionFinder {

    private final GradeProjectionFinder gradeProjectionFinder;

    public AcademicRecordGradeProjectionFinder(GradeProjectionFinder gradeProjectionFinder) {
        this.gradeProjectionFinder = gradeProjectionFinder;
    }

    public StudentGradeProjectionResponse findOfProgramEnrollment(Long enrollmentId) {
        return StudentGradeProjectionResponse.from(gradeProjectionFinder.findOfProgramEnrollment(enrollmentId));
    }
}
