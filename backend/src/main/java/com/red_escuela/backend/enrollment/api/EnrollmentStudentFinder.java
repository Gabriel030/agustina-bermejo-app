package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
@Transactional(readOnly = true)
public class EnrollmentStudentFinder {
    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final CourseEnrollmentRepository courseEnrollmentRepository;

    public EnrollmentStudentFinder(ProgramEnrollmentRepository programEnrollmentRepository, CourseEnrollmentRepository courseEnrollmentRepository) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.courseEnrollmentRepository = courseEnrollmentRepository;
    }

    public List<Long> findProgramEnrollmentIdsByStudentId(Long studentId) {
        return programEnrollmentRepository.findIdsByStudentId(studentId);
    }

    public List<Long> findCourseEnrollmentIdsByStudentId(Long studentId) {
        return courseEnrollmentRepository.findIdsByStudentId(studentId);
    }

    public Optional<Long> findStudentPersonIdByProgramEnrollmentId(Long programEnrollmentId) {
        return programEnrollmentRepository.findStudentPersonIdById(programEnrollmentId);
    }

    public Optional<Long> findStudentPersonIdByCourseEnrollmentId(Long courseEnrollmentId) {
        return courseEnrollmentRepository.findStudentPersonIdById(courseEnrollmentId);
    }
}
