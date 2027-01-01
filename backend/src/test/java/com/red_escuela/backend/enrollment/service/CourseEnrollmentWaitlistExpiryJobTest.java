package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.shared.scheduling.ScheduledJobItemCounter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CourseEnrollmentWaitlistExpiryJobTest {

    @Test
    void aFailingCourseDoesNotPreventExpiringTheWaitlistOfTheOthers() {
        CourseCatalogFinder courseCatalogFinder = mock(CourseCatalogFinder.class);
        CourseWaitlistExpiration courseWaitlistExpiration = mock(CourseWaitlistExpiration.class);
        CourseEnrollmentRepository repository = mock(CourseEnrollmentRepository.class);
        when(repository.findEditionIdsWithWaitlist(EnrollmentStatus.WAITLISTED)).thenReturn(List.of(1L, 2L, 3L));
        when(courseCatalogFinder.hasEditionWaitlistDeadlinePassed(eq(1L), any(LocalDate.class))).thenReturn(true);
        when(courseCatalogFinder.hasEditionWaitlistDeadlinePassed(eq(2L), any(LocalDate.class))).thenReturn(true);
        doThrow(new IllegalStateException("fila inconsistente")).when(courseWaitlistExpiration).expire(eq(1L));

        new CourseEnrollmentWaitlistExpiryJob(courseCatalogFinder, courseWaitlistExpiration, java.time.Clock.systemDefaultZone(), new ScheduledJobItemCounter(new SimpleMeterRegistry()), org.mockito.Mockito.mock(CourseSeatHolds.class), repository).expireWaitlists();

        verify(courseWaitlistExpiration).expire(1L);
        verify(courseWaitlistExpiration).expire(2L);
        verify(courseWaitlistExpiration, never()).expire(3L);
    }
}
