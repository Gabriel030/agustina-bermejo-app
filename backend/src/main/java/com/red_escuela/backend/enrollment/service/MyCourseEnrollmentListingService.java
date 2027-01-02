package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.enrollment.dto.MyCourseEnrollmentResponse;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MyCourseEnrollmentListingService {

    private final CourseEnrollmentService courseEnrollmentService;

    private final CourseCatalogFinder courseCatalogFinder;

    public MyCourseEnrollmentListingService(CourseEnrollmentService courseEnrollmentService,
                                            CourseCatalogFinder courseCatalogFinder) {
        this.courseEnrollmentService = courseEnrollmentService;
        this.courseCatalogFinder = courseCatalogFinder;
    }

    public List<MyCourseEnrollmentResponse> listCourseEnrollmentsWithEditionDates(Long studentId) {
        return courseEnrollmentService.listByStudent(studentId).stream()
                .map(enrollment -> MyCourseEnrollmentResponse.from(
                        enrollment, courseEnrollmentService.calculateApprovedModulesPercentage(enrollment),
                        courseCatalogFinder.findEffectiveEditionDates(enrollment.getAcademicOfferingCycleId())))
                .toList();
    }
}
