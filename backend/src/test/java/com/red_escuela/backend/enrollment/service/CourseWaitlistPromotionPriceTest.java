package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CourseWaitlistPromotionPriceTest {

    @Test
    @Tag("D-584")
    void leavingTheWaitlistAgreesThePriceOfThatMoment() {
        CourseEnrollmentRepository repository = mock(CourseEnrollmentRepository.class);
        CourseAgreedPriceRecorder recorder = mock(CourseAgreedPriceRecorder.class);
        CourseWaitlistQueue queue = new CourseWaitlistQueue(repository, null, null, null, null, recorder);
        Course course = new Course();
        course.setId(5L);
        CourseEnrollment waiting = new CourseEnrollment();
        waiting.setCourse(course);
        waiting.setAcademicOfferingCycleId(9L);
        waiting.setStatus(EnrollmentStatus.WAITLISTED);
        when(repository.findById(3L)).thenReturn(Optional.of(waiting));
        when(recorder.findPriceVersionIdAgreedNow(5L, 9L)).thenReturn(44L);

        queue.promote(3L);

        assertThat(waiting.getAgreedPriceVersionId()).isEqualTo(44L);
    }
}
