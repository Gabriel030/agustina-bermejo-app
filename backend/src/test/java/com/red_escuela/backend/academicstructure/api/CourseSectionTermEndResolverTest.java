package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.CourseEditionPeriod;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.entity.TermEnrollmentOverride;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class CourseSectionTermEndResolverTest {

    private static final LocalDateTime TERM_START = LocalDateTime.of(2026, 3, 1, 0, 0);
    private static final LocalDateTime TERM_END = LocalDateTime.of(2026, 7, 1, 0, 0);
    private static final LocalDateTime TERM_ENROLLMENT_END = LocalDateTime.of(2026, 3, 20, 0, 0);

    private final CourseSectionTermEndResolver resolver = new CourseSectionTermEndResolver();

    @Test
    void courseCommissionDatesWinOverTheTerm() {
        CourseSubjectSection section = sectionWith(new CourseEditionPeriod(LocalDate.of(2026, 9, 7),
                LocalDate.of(2026, 11, 6), null, LocalDateTime.of(2026, 10, 5, 23, 59, 59)));

        assertThat(resolver.termStartDate(section)).isEqualTo(LocalDate.of(2026, 9, 7));
        assertThat(resolver.termEndDate(section)).isEqualTo(LocalDate.of(2026, 11, 6));
        assertThat(section.registrationClosesAt()).isEqualTo(LocalDateTime.of(2026, 10, 5, 23, 59, 59));
        assertThat(resolver.periodOf(section).termId()).isNull();
    }

    @Test
    void sectionWithoutCycleKeepsTheTermDates() {
        CourseSubjectSection section = sectionWith(null);
        section.setAcademicOfferingCycle(null);

        assertThat(resolver.termStartDate(section)).isEqualTo(TERM_START.toLocalDate());
        assertThat(resolver.termEndDate(section)).isEqualTo(TERM_END.toLocalDate());
        assertThat(section.registrationClosesAt()).isEqualTo(TERM_ENROLLMENT_END);
        assertThat(resolver.periodOf(section).termId()).isEqualTo(4L);
    }

    @Test
    void cycleWithoutOwnDatesKeepsTheTermDates() {
        CourseSubjectSection section = sectionWith(new CourseEditionPeriod(null, null, null, null));

        assertThat(resolver.termEndDate(section)).isEqualTo(TERM_END.toLocalDate());
        assertThat(section.registrationClosesAt()).isEqualTo(TERM_ENROLLMENT_END);
    }

    @Test
    void commissionRegistrationCloseIgnoresTheTermOverride() {
        CourseSubjectSection section = sectionWith(new CourseEditionPeriod(null, null, null,
                LocalDateTime.of(2026, 10, 5, 0, 0)));
        section.getTerm().setEnrollmentOverride(TermEnrollmentOverride.OPEN);

        assertThat(section.hasRegistrationEndedAt(LocalDateTime.of(2026, 10, 6, 0, 0))).isTrue();
        assertThat(section.hasRegistrationEndedAt(LocalDateTime.of(2026, 10, 4, 0, 0))).isFalse();
    }

    private static CourseSubjectSection sectionWith(CourseEditionPeriod period) {
        Term term = new Term();
        term.setId(4L);
        term.setStartDate(TERM_START);
        term.setEndDate(TERM_END);
        term.setEnrollmentEnd(TERM_ENROLLMENT_END);
        AcademicOfferingCycle cycle = new AcademicOfferingCycle();
        cycle.setCoursePeriod(period);
        CourseSubjectSection section = new CourseSubjectSection();
        section.setTerm(term);
        section.setAcademicOfferingCycle(cycle);
        return section;
    }
}
