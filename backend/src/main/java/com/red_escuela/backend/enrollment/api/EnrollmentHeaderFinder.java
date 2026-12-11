package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.EnrollmentHeaderRow;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class EnrollmentHeaderFinder {

    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final CourseEnrollmentRepository courseEnrollmentRepository;

    public EnrollmentHeaderFinder(ProgramEnrollmentRepository programEnrollmentRepository, CourseEnrollmentRepository courseEnrollmentRepository) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.courseEnrollmentRepository = courseEnrollmentRepository;
    }

    public Optional<EnrollmentHeader> findProgramEnrollmentHeader(Long programEnrollmentId) {
        return Optional.ofNullable(findProgramEnrollmentHeadersById(List.of(programEnrollmentId)).get(programEnrollmentId));
    }

    public Optional<EnrollmentHeader> findCourseEnrollmentHeader(Long courseEnrollmentId) {
        return Optional.ofNullable(findCourseEnrollmentHeadersById(List.of(courseEnrollmentId)).get(courseEnrollmentId));
    }

    public Map<Long, EnrollmentHeader> findProgramEnrollmentHeadersById(Collection<Long> programEnrollmentIds) {
        return programEnrollmentIds.isEmpty() ? Map.of() : byEnrollmentId(programEnrollmentRepository.findHeaderRowsByIdIn(programEnrollmentIds));
    }

    public Map<Long, EnrollmentHeader> findCourseEnrollmentHeadersById(Collection<Long> courseEnrollmentIds) {
        return courseEnrollmentIds.isEmpty() ? Map.of() : byEnrollmentId(courseEnrollmentRepository.findHeaderRowsByIdIn(courseEnrollmentIds));
    }

    public List<EnrollmentHeader> findProgramEnrollmentHeadersByStudentId(Long studentId) {
        return programEnrollmentRepository.findHeaderRowsByStudentId(studentId).stream().map(this::headerOf).toList();
    }

    public List<EnrollmentHeader> findCourseEnrollmentHeadersByStudentId(Long studentId) {
        return courseEnrollmentRepository.findHeaderRowsByStudentId(studentId).stream().map(this::headerOf).toList();
    }

    private Map<Long, EnrollmentHeader> byEnrollmentId(List<EnrollmentHeaderRow> rows) {
        return rows.stream().map(this::headerOf).collect(Collectors.toMap(EnrollmentHeader::enrollmentId, Function.identity()));
    }

    private EnrollmentHeader headerOf(EnrollmentHeaderRow row) {
        return new EnrollmentHeader(row.getEnrollmentId(), row.getStudentId(), row.getStudentDni(), row.getOfferingId(), row.getOfferingName());
    }
}
