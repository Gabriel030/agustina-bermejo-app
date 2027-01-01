package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.repository.TargetStudentCount;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;
import com.red_escuela.backend.academicstructure.api.CourseOccupiedSeatsPort;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CourseOccupiedSeatsCounter implements CourseOccupiedSeatsPort {

    private static final List<EnrollmentStatus> OCCUPYING_STATUSES =
            EnrollmentStatus.attending();

    private final CourseEnrollmentRepository courseEnrollmentRepository;

    public CourseOccupiedSeatsCounter(CourseEnrollmentRepository courseEnrollmentRepository) {
        this.courseEnrollmentRepository = courseEnrollmentRepository;
    }

    @Override
    public Map<Long, Long> countOccupiedSeatsByEdition(Collection<Long> editionIds) {
        if (editionIds.isEmpty()) {
            return Map.of();
        }
        return courseEnrollmentRepository.countTakenSeatsByEditionIds(editionIds, OCCUPYING_STATUSES).stream()
                .collect(Collectors.toMap(TargetStudentCount::getTargetId, TargetStudentCount::getTotal));
    }
}
