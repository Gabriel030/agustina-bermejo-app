package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.CourseOccupiedSeatsPort;
import com.red_escuela.backend.academicstructure.dto.CourseOpenEditionResponse;
import com.red_escuela.backend.academicstructure.dto.CourseResponse;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.CourseEditionPeriod;
import com.red_escuela.backend.academicstructure.repository.AcademicOfferingCycleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CourseEditionAvailabilityReader {

    private final AcademicOfferingCycleRepository cycleRepository;
    private final CourseOccupiedSeatsPort courseOccupiedSeatsPort;
    private final Clock clock;

    public CourseEditionAvailabilityReader(AcademicOfferingCycleRepository cycleRepository,
                                           CourseOccupiedSeatsPort courseOccupiedSeatsPort, Clock clock) {
        this.cycleRepository = cycleRepository;
        this.courseOccupiedSeatsPort = courseOccupiedSeatsPort;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public CourseResponse addAvailability(CourseResponse course) {
        return addAvailability(List.of(course)).get(0);
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> addAvailability(List<CourseResponse> courses) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<AcademicOfferingCycle> open = cycleRepository.findByCourseIdInAndStatusOrderById(
                        courses.stream().map(CourseResponse::getId).toList(), AcademicOfferingCycleStatus.APPROVED).stream()
                .filter(cycle -> cycle.isRegistrationOpenAt(now))
                .toList();
        Map<Long, Long> occupied = courseOccupiedSeatsPort.countOccupiedSeatsByEdition(
                open.stream().map(AcademicOfferingCycle::getId).toList());
        Map<Long, List<CourseOpenEditionResponse>> editionsByCourse = open.stream().collect(Collectors.groupingBy(
                cycle -> cycle.getCourse().getId(),
                Collectors.mapping(cycle -> toResponse(cycle, occupied.getOrDefault(cycle.getId(), 0L)), Collectors.toList())));
        return courses.stream()
                .map(course -> course.withOpenEditions(editionsByCourse.getOrDefault(course.getId(), List.of())))
                .toList();
    }

    private static CourseOpenEditionResponse toResponse(AcademicOfferingCycle cycle, long occupiedSeats) {
        CourseEditionPeriod period = cycle.getCoursePeriod();
        return new CourseOpenEditionResponse(cycle.getId(),
                period == null ? null : period.getStartDate(),
                period == null ? null : period.getEndDate(),
                period == null ? null : period.getRegistrationStart(),
                period == null ? null : period.getRegistrationEnd(),
                cycle.getTeachingMode() == null ? null : cycle.getTeachingMode().name(),
                cycle.getCapacity() != null && occupiedSeats >= cycle.getCapacity(),
                cycle.getCapacity() == null ? null : (int) Math.max(cycle.getCapacity() - occupiedSeats, 0));
    }
}
