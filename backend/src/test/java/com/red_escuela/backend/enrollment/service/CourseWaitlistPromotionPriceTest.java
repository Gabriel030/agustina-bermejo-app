package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CourseWaitlistPromotionPriceTest {

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    @Tag("D-584")
    void leavingTheWaitlistAgreesThePriceOfThatMomentWithOrWithoutASeatHold(boolean held) {
        CourseEnrollmentRepository repository = mock(CourseEnrollmentRepository.class);
        CourseSeatHolds seatHolds = mock(CourseSeatHolds.class);
        CourseAgreedPriceRecorder recorder = mock(CourseAgreedPriceRecorder.class);
        CourseWaitlistQueue queue = new CourseWaitlistQueue(repository, null, null, null, null, recorder, seatHolds);
        Course course = new Course();
        course.setId(5L);
        CourseEnrollment waiting = new CourseEnrollment();
        waiting.setCourse(course);
        waiting.setAcademicOfferingCycleId(9L);
        waiting.setStatus(EnrollmentStatus.WAITLISTED);
        when(repository.findById(3L)).thenReturn(Optional.of(waiting));
        when(recorder.findPriceVersionIdAgreedNow(5L, 9L)).thenReturn(44L);

        when(seatHolds.holdSeatUntilElapsedMonthsArePaid(waiting, null)).thenReturn(held);

        queue.promote(3L);

        assertThat(waiting.getAgreedPriceVersionId()).isEqualTo(44L);
    }
}
