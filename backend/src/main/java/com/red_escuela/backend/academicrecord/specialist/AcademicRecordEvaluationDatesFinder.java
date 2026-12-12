package com.red_escuela.backend.academicrecord.specialist;

import com.red_escuela.backend.academicrecord.dto.StudentEvaluationDatesResponse;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.evaluation.api.SectionEvaluationDatesFinder;
import org.springframework.stereotype.Service;

@Service
public class AcademicRecordEvaluationDatesFinder {

    private final SectionEvaluationDatesFinder datesFinder;

    public AcademicRecordEvaluationDatesFinder(SectionEvaluationDatesFinder datesFinder) {
        this.datesFinder = datesFinder;
    }

    public StudentEvaluationDatesResponse findOfProgramSection(Long sectionId) {
        return StudentEvaluationDatesResponse.from(datesFinder.findPublished(SectionKind.PROGRAM, sectionId));
    }

    public StudentEvaluationDatesResponse findOfCourseSection(Long sectionId) {
        return StudentEvaluationDatesResponse.from(datesFinder.findPublished(SectionKind.COURSE, sectionId));
    }
}
