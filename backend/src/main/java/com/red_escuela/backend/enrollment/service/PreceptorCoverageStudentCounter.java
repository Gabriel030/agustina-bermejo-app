package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.CourseSubjectSectionEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.SubjectSectionEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.TargetStudentCount;
import com.red_escuela.backend.identity.api.PreceptorCoverageStudentCountPort;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class PreceptorCoverageStudentCounter implements PreceptorCoverageStudentCountPort {

    private final SubjectSectionEnrollmentRepository subjectSectionEnrollmentRepository;
    private final CourseSubjectSectionEnrollmentRepository courseSectionEnrollmentRepository;
    private final CourseEnrollmentRepository courseEnrollmentRepository;
    private final ProgramEnrollmentRepository programEnrollmentRepository;

    public PreceptorCoverageStudentCounter(SubjectSectionEnrollmentRepository subjectSectionEnrollmentRepository,
                                           CourseSubjectSectionEnrollmentRepository courseSectionEnrollmentRepository,
                                           CourseEnrollmentRepository courseEnrollmentRepository,
                                           ProgramEnrollmentRepository programEnrollmentRepository) {
        this.subjectSectionEnrollmentRepository = subjectSectionEnrollmentRepository;
        this.courseSectionEnrollmentRepository = courseSectionEnrollmentRepository;
        this.courseEnrollmentRepository = courseEnrollmentRepository;
        this.programEnrollmentRepository = programEnrollmentRepository;
    }

    @Override
    public Map<Long, Integer> countStudents(PreceptorTargetKind kind, Collection<Long> targetIds) {
        if (targetIds.isEmpty()) {
            return Map.of();
        }
        List<EnrollmentStatus> seated = EnrollmentStatus.occupyingSeat();
        List<TargetStudentCount> counts = switch (kind) {
            case SUBJECT_SECTION -> subjectSectionEnrollmentRepository.countStudentsBySectionIds(targetIds, seated);
            case COURSE_SECTION -> courseSectionEnrollmentRepository.countStudentsBySectionIds(targetIds, seated);
            case COURSE -> courseEnrollmentRepository.countStudentsByCourseIds(targetIds, seated);
            case PROGRAM_COHORT -> programEnrollmentRepository.countStudentsByCohortIds(targetIds, ProgramEnrollmentStatus.ENROLLED);
        };
        return counts.stream().collect(Collectors.toMap(TargetStudentCount::getTargetId, count -> count.getTotal().intValue()));
    }
}
