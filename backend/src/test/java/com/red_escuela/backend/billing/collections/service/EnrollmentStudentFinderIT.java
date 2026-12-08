package com.red_escuela.backend.billing.collections.service;

import com.red_escuela.backend.enrollment.api.EnrollmentStudentFinder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

class EnrollmentStudentFinderIT extends AbstractLateFeeScenarioIT {
    private static final long MISSING_ID = Long.MAX_VALUE;

    @Autowired
    private EnrollmentStudentFinder finder;

    @Test
    void findsCourseEnrollmentIdsOfTheStudent() {
        arrange(2041);

        assertThat(finder.findCourseEnrollmentIdsByStudentId(student.getId())).containsExactly(enrollment.getId());
        assertThat(finder.findProgramEnrollmentIdsByStudentId(student.getId())).isEmpty();
    }

    @Test
    void doesNotReturnEnrollmentsOfAnotherStudent() {
        arrange(2042);

        assertThat(finder.findCourseEnrollmentIdsByStudentId(persistAnotherStudent().getId())).isEmpty();
    }

    @Test
    void resolvesThePersonIdAndNotTheStudentId() {
        jdbc.queryForObject("select nextval(pg_get_serial_sequence('student', 'id'))", Long.class);
        arrange(2043);

        assertThat(student.getId()).isNotEqualTo(person.getId());
        assertThat(finder.findStudentPersonIdByCourseEnrollmentId(enrollment.getId())).contains(person.getId());
    }

    @Test
    void returnsEmptyWhenTheEnrollmentDoesNotExist() {
        assertThat(finder.findStudentPersonIdByCourseEnrollmentId(MISSING_ID)).isEmpty();
        assertThat(finder.findStudentPersonIdByProgramEnrollmentId(MISSING_ID)).isEmpty();
    }
}
