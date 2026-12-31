package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.exception.InvalidCourseEditionDatesException;
import com.red_escuela.backend.academicstructure.exception.InvalidRegistrationWindowException;
import com.red_escuela.backend.testsupport.TermFixtures;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CourseEditionPeriodResolverTest {

    private static final LocalDateTime TERM_START = LocalDateTime.of(2027, 3, 1, 0, 0);
    private static final LocalDateTime TERM_END = LocalDateTime.of(2027, 12, 15, 0, 0);

    private Term term() {
        var term = TermFixtures.newTerm();
        term.setStartDate(TERM_START);
        term.setEndDate(TERM_END);
        return term;
    }

    private Course course(Integer months) {
        return Course.builder()
                .durationMonths(months)
                .registrationStart(LocalDateTime.of(2027, 2, 1, 0, 0))
                .registrationEnd(LocalDateTime.of(2027, 2, 28, 0, 0))
                .build();
    }

    @Test
    void omittedDatesKeepTheTermDatesAndTheCourseRegistrationWindow() {
        var period = CourseEditionPeriodResolver.resolve(null, null, null, null, course(5), term());

        assertThat(period.getStartDate()).isEqualTo(TERM_START.toLocalDate());
        assertThat(period.getEndDate()).isEqualTo(TERM_END.toLocalDate());
        assertThat(period.getRegistrationStart()).isEqualTo(LocalDateTime.of(2027, 2, 1, 0, 0));
        assertThat(period.getRegistrationEnd()).isEqualTo(LocalDateTime.of(2027, 2, 28, 0, 0));
    }

    @Test
    void ownStartDateEndsAfterTheCourseDurationEvenAcrossTheYearEnd() {
        var period = CourseEditionPeriodResolver.resolve(LocalDate.of(2027, 10, 15), null, null, null, course(5), term());

        assertThat(period.getStartDate()).isEqualTo(LocalDate.of(2027, 10, 15));
        assertThat(period.getEndDate()).isEqualTo(LocalDate.of(2028, 3, 14));
    }

    @Test
    void ownStartDateClosesRegistrationFourWeeksLater() {
        var period = CourseEditionPeriodResolver.resolve(LocalDate.of(2027, 10, 15), null, null, null, course(5), term());

        assertThat(period.getRegistrationStart()).isNull();
        assertThat(period.getRegistrationEnd()).isEqualTo(LocalDateTime.of(2027, 11, 12, 23, 59, 59));
    }

    @Test
    void courseWithoutDurationEndsWithTheTerm() {
        var period = CourseEditionPeriodResolver.resolve(LocalDate.of(2027, 5, 3), null, null, null, course(null), term());

        assertThat(period.getEndDate()).isEqualTo(TERM_END.toLocalDate());
    }

    @Test
    void requestedDatesWinOverDefaults() {
        var period = CourseEditionPeriodResolver.resolve(LocalDate.of(2027, 8, 2), LocalDate.of(2027, 9, 30),
                LocalDateTime.of(2027, 7, 1, 0, 0), LocalDateTime.of(2027, 8, 10, 0, 0), course(5), term());

        assertThat(period.getEndDate()).isEqualTo(LocalDate.of(2027, 9, 30));
        assertThat(period.getRegistrationStart()).isEqualTo(LocalDateTime.of(2027, 7, 1, 0, 0));
        assertThat(period.getRegistrationEnd()).isEqualTo(LocalDateTime.of(2027, 8, 10, 0, 0));
    }

    @Test
    void endBeforeStartIsRejected() {
        assertThatThrownBy(() -> CourseEditionPeriodResolver.resolve(
                LocalDate.of(2027, 8, 2), LocalDate.of(2027, 8, 1), null, null, course(5), term()))
                .isInstanceOf(InvalidCourseEditionDatesException.class);
    }

    @Test
    void registrationClosingBeforeItOpensIsRejected() {
        assertThatThrownBy(() -> CourseEditionPeriodResolver.resolve(LocalDate.of(2027, 8, 2), null,
                LocalDateTime.of(2027, 7, 10, 0, 0), LocalDateTime.of(2027, 7, 1, 0, 0), course(5), term()))
                .isInstanceOf(InvalidRegistrationWindowException.class);
    }

    @Test
    void invertedCourseWindowIsNotCopiedToTheEdition() {
        var course = Course.builder()
                .registrationStart(LocalDateTime.of(2027, 3, 1, 0, 0))
                .registrationEnd(LocalDateTime.of(2027, 2, 1, 0, 0))
                .build();

        var period = CourseEditionPeriodResolver.resolve(null, null, null, null, course, term());

        assertThat(period.getRegistrationStart()).isNull();
        assertThat(period.getRegistrationEnd()).isNull();
    }
}
