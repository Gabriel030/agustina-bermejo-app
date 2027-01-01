package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.CourseOccupiedSeatsPort;
import com.red_escuela.backend.academicstructure.dto.CourseOpenEditionResponse;
import com.red_escuela.backend.academicstructure.dto.CourseResponse;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.repository.AcademicOfferingCycleRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CourseEditionAvailabilityReaderTest {

    @Test
    void reportsFreeSeatsPerEdition() {
        AcademicOfferingCycleRepository cycleRepository = mock(AcademicOfferingCycleRepository.class);
        CourseOccupiedSeatsPort occupiedSeats = mock(CourseOccupiedSeatsPort.class);
        Course course = mock(Course.class);
        when(course.getId()).thenReturn(1L);
        List<AcademicOfferingCycle> editions = List.of(edition(course, 10L, 20), edition(course, 11L, 5),
                edition(course, 12L, null));
        when(cycleRepository.findByCourseIdInAndStatusOrderById(any(), any())).thenReturn(editions);
        when(occupiedSeats.countOccupiedSeatsByEdition(any())).thenReturn(Map.of(10L, 8L, 11L, 7L, 12L, 3L));
        CourseResponse response = CourseResponse.builder().id(1L).build();

        CourseResponse available = new CourseEditionAvailabilityReader(cycleRepository, occupiedSeats,
                Clock.fixed(Instant.parse("2027-03-01T12:00:00Z"), ZoneOffset.UTC)).addAvailability(response);

        assertThat(available.getOpenEditions())
                .extracting(CourseOpenEditionResponse::availableSeats, CourseOpenEditionResponse::full)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(12, false),
                        org.assertj.core.groups.Tuple.tuple(0, true),
                        org.assertj.core.groups.Tuple.tuple(null, false));
    }

    private static AcademicOfferingCycle edition(Course course, long id, Integer capacity) {
        AcademicOfferingCycle cycle = mock(AcademicOfferingCycle.class);
        when(cycle.getId()).thenReturn(id);
        when(cycle.getCourse()).thenReturn(course);
        when(cycle.getCapacity()).thenReturn(capacity);
        when(cycle.isRegistrationOpenAt(any())).thenReturn(true);
        return cycle;
    }
}
