package com.red_escuela.backend.academicrecord.specialist;

import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.CourseSubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.exception.SectionEnrollmentNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AcademicRecordEnrollmentOwnershipChecker {

    private final SectionEnrollmentFinder sectionEnrollmentFinder;

    public AcademicRecordEnrollmentOwnershipChecker(SectionEnrollmentFinder sectionEnrollmentFinder) {
        this.sectionEnrollmentFinder = sectionEnrollmentFinder;
    }

    public void requireProgramEnrollmentOf(Long enrollmentId, Long studentId) {
        sectionEnrollmentFinder.requireProgramEnrollmentOf(enrollmentId, studentId);
    }

    public void requireCourseEnrollmentOf(Long enrollmentId, Long studentId) {
        sectionEnrollmentFinder.requireCourseEnrollmentOf(enrollmentId, studentId);
    }

    public Long requireLiveProgramSectionIdOf(Long enrollmentId, Long studentId) {
        SubjectSectionEnrollment enrollment = sectionEnrollmentFinder.requireProgramEnrollmentOf(enrollmentId, studentId);
        requireLive(enrollment.getStatus(), enrollmentId);
        return enrollment.getSubjectSection().getId();
    }

    public Long requireLiveCourseSectionIdOf(Long enrollmentId, Long studentId) {
        CourseSubjectSectionEnrollment enrollment = sectionEnrollmentFinder.requireCourseEnrollmentOf(enrollmentId, studentId);
        requireLive(enrollment.getStatus(), enrollmentId);
        return enrollment.getCourseSubjectSection().getId();
    }

    private void requireLive(EnrollmentStatus status, Long enrollmentId) {
        if (!EnrollmentStatus.occupyingOrGraded().contains(status)) {
            throw new SectionEnrollmentNotFoundException(enrollmentId);
        }
    }
}
