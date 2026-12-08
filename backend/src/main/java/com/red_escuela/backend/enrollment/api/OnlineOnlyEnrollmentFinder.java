package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

@Component
@Transactional(readOnly = true)
public class OnlineOnlyEnrollmentFinder {
    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final CourseEnrollmentRepository courseEnrollmentRepository;

    public OnlineOnlyEnrollmentFinder(ProgramEnrollmentRepository programEnrollmentRepository, CourseEnrollmentRepository courseEnrollmentRepository) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.courseEnrollmentRepository = courseEnrollmentRepository;
    }

    public Set<Long> findOnlineOnlyProgramEnrollmentIds(Collection<Long> programEnrollmentIds) {
        return programEnrollmentIds.isEmpty() ? Set.of() : new HashSet<>(programEnrollmentRepository.findIdsOfOnlineOnlyEnrollments(programEnrollmentIds));
    }

    public Set<Long> findOnlineOnlyCourseEnrollmentIds(Collection<Long> courseEnrollmentIds) {
        return courseEnrollmentIds.isEmpty() ? Set.of() : new HashSet<>(courseEnrollmentRepository.findIdsOfOnlineOnlyEnrollments(courseEnrollmentIds));
    }
}
