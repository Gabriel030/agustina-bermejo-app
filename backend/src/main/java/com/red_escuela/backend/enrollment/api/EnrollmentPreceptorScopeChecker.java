package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseSubjectSectionEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.SubjectSectionEnrollmentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Component
@Transactional(readOnly = true)
public class EnrollmentPreceptorScopeChecker {

    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final SubjectSectionEnrollmentRepository subjectSectionEnrollmentRepository;
    private final CourseSubjectSectionEnrollmentRepository courseSectionEnrollmentRepository;

    public EnrollmentPreceptorScopeChecker(ProgramEnrollmentRepository programEnrollmentRepository,
                                           SubjectSectionEnrollmentRepository subjectSectionEnrollmentRepository,
                                           CourseSubjectSectionEnrollmentRepository courseSectionEnrollmentRepository) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.subjectSectionEnrollmentRepository = subjectSectionEnrollmentRepository;
        this.courseSectionEnrollmentRepository = courseSectionEnrollmentRepository;
    }

    public boolean isProgramEnrollmentInScope(Long programEnrollmentId, Set<Long> subjectSectionIds, Set<Long> programCohortIds) {
        if (!programCohortIds.isEmpty() && programEnrollmentRepository.existsByIdAndProgramCohortIdIn(programEnrollmentId, programCohortIds)) {
            return true;
        }
        return !subjectSectionIds.isEmpty() && subjectSectionEnrollmentRepository
                .existsByProgramEnrollmentIdAndSubjectSectionIdInAndStatusIn(programEnrollmentId, subjectSectionIds, EnrollmentStatus.occupyingSeat());
    }

    public boolean isCourseEnrollmentInScope(Long courseEnrollmentId, Set<Long> courseSectionIds) {
        return !courseSectionIds.isEmpty() && courseSectionEnrollmentRepository
                .existsByCourseEnrollmentIdAndCourseSubjectSectionIdInAndStatusIn(courseEnrollmentId, courseSectionIds, EnrollmentStatus.occupyingSeat());
    }
}
