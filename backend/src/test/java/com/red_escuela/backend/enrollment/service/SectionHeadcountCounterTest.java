package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.SectionHeadcount;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseSubjectSectionEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.SubjectSectionEnrollmentRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SectionHeadcountCounterTest {

    private final SubjectSectionEnrollmentRepository programRepository = mock(SubjectSectionEnrollmentRepository.class);
    private final CourseSubjectSectionEnrollmentRepository courseRepository = mock(CourseSubjectSectionEnrollmentRepository.class);
    private final SectionHeadcountCounter counter = new SectionHeadcountCounter(programRepository, courseRepository);

    @Test
    void programSectionCountsSeatedStudentsAndThoseRepeating() {
        when(programRepository.countBySubjectSectionIdAndStatusIn(7L, EnrollmentStatus.occupyingOrGraded())).thenReturn(12L);
        when(programRepository.countBySubjectSectionIdAndStatusInAndAttemptNumberGreaterThan(7L, EnrollmentStatus.occupyingOrGraded(), 1))
                .thenReturn(3L);

        assertThat(counter.countHeadcount(SectionKind.PROGRAM, 7L)).isEqualTo(new SectionHeadcount(12, 3));
    }

    @Test
    void courseSectionIsCountedFromCourseEnrollments() {
        when(courseRepository.countByCourseSubjectSectionIdAndStatusIn(7L, EnrollmentStatus.occupyingOrGraded())).thenReturn(5L);
        when(courseRepository.countByCourseSubjectSectionIdAndStatusInAndAttemptNumberGreaterThan(7L, EnrollmentStatus.occupyingOrGraded(), 1))
                .thenReturn(1L);

        assertThat(counter.countHeadcount(SectionKind.COURSE, 7L)).isEqualTo(new SectionHeadcount(5, 1));
    }
}
