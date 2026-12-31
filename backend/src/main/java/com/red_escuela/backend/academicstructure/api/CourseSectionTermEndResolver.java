package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Component
@Transactional(readOnly = true)
public class CourseSectionTermEndResolver {

    public LocalDate termEndDate(CourseSubjectSection section) {
        return section.periodEnd().toLocalDate();
    }

    public LocalDate termStartDate(CourseSubjectSection section) {
        return section.periodStart().toLocalDate();
    }

    public TermPeriodView periodOf(CourseSubjectSection section) {
        Long sharedTermId = section.hasOwnPeriod() ? null : section.getTerm().getId();
        return new TermPeriodView(sharedTermId, section.periodStart(), section.periodEnd());
    }
}
