package com.red_escuela.backend.testsupport;

import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.identity.entity.Person;

import java.time.LocalDateTime;

public final class CourseEditionFixtures {

    private CourseEditionFixtures() {
    }

    public static AcademicOfferingCycle newEdition(Course course, Term term, AcademicOfferingCycleStatus status, Person creator) {
        AcademicOfferingCycle edition = new AcademicOfferingCycle();
        edition.setTerm(term);
        edition.assignCourse(course);
        edition.setStatus(status);
        edition.setCreatedBy(creator);
        edition.setCreatedAt(LocalDateTime.of(2026, 1, 10, 10, 0));
        return edition;
    }
}
