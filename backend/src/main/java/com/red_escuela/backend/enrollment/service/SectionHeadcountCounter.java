package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.SectionHeadcount;
import com.red_escuela.backend.academicstructure.api.SectionHeadcountPort;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseSubjectSectionEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.SubjectSectionEnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class SectionHeadcountCounter implements SectionHeadcountPort {

    private static final int FIRST_ATTEMPT = 1;

    private final SubjectSectionEnrollmentRepository programRepository;
    private final CourseSubjectSectionEnrollmentRepository courseRepository;

    public SectionHeadcountCounter(SubjectSectionEnrollmentRepository programRepository,
                                   CourseSubjectSectionEnrollmentRepository courseRepository) {
        this.programRepository = programRepository;
        this.courseRepository = courseRepository;
    }

    @Override
    public SectionHeadcount countHeadcount(SectionKind kind, Long sectionId) {
        List<EnrollmentStatus> seated = EnrollmentStatus.occupyingOrGraded();
        if (kind == SectionKind.COURSE) {
            return new SectionHeadcount(
                    courseRepository.countByCourseSubjectSectionIdAndStatusIn(sectionId, seated),
                    courseRepository.countByCourseSubjectSectionIdAndStatusInAndAttemptNumberGreaterThan(sectionId, seated, FIRST_ATTEMPT));
        }
        return new SectionHeadcount(
                programRepository.countBySubjectSectionIdAndStatusIn(sectionId, seated),
                programRepository.countBySubjectSectionIdAndStatusInAndAttemptNumberGreaterThan(sectionId, seated, FIRST_ATTEMPT));
    }
}
