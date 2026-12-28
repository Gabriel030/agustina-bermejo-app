package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.academicstructure.exception.InstructorNotFoundException;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionInstructorRepository;
import com.red_escuela.backend.academicstructure.repository.InstructorRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionInstructorRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Transactional(readOnly = true)
public class InstructorFinder {

    private final InstructorRepository instructorRepository;
    private final SubjectSectionInstructorRepository subjectSectionInstructorRepository;
    private final CourseSubjectSectionInstructorRepository courseSubjectSectionInstructorRepository;

    public InstructorFinder(InstructorRepository instructorRepository,
            SubjectSectionInstructorRepository subjectSectionInstructorRepository,
            CourseSubjectSectionInstructorRepository courseSubjectSectionInstructorRepository) {
        this.instructorRepository = instructorRepository;
        this.subjectSectionInstructorRepository = subjectSectionInstructorRepository;
        this.courseSubjectSectionInstructorRepository = courseSubjectSectionInstructorRepository;
    }

    public void requireExists(Long instructorId) {
        if (!instructorRepository.existsById(instructorId)) {
            throw new InstructorNotFoundException(instructorId);
        }
    }

    public boolean isActive(Long instructorId) {
        return instructorRepository.existsByIdAndPersonStatus(instructorId, StatusType.ACTIVE);
    }

    public List<Long> findActiveLeadInstructorIdsOfSubject(Long subjectId) {
        return subjectSectionInstructorRepository.findDistinctInstructorIdsBySubjectIdAndRole(subjectId, InstructorRole.LEAD).stream()
                .filter(this::isActive)
                .toList();
    }

    public List<Long> findActiveLeadInstructorIdsOfCourseSubject(Long courseSubjectId) {
        return courseSubjectSectionInstructorRepository.findDistinctInstructorIdsByCourseSubjectIdAndRole(courseSubjectId, InstructorRole.LEAD).stream()
                .filter(this::isActive)
                .toList();
    }

    public boolean teachesSubject(Long instructorId, Long subjectId) {
        return subjectSectionInstructorRepository.existsByInstructorIdAndSectionSubjectId(instructorId, subjectId);
    }

    public boolean teachesCourseSubject(Long instructorId, Long courseSubjectId) {
        return courseSubjectSectionInstructorRepository
                .existsByInstructorIdAndSectionCourseSubjectId(instructorId, courseSubjectId);
    }
}
