package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.academicstructure.api.CourseEditionDatesView;
import com.red_escuela.backend.enrollment.api.CourseAgreedPricePort;
import org.springframework.stereotype.Component;

@Component
public class CourseAgreedPriceRecorder {
    private final CourseCatalogFinder courseCatalogFinder;
    private final CourseAgreedPricePort courseAgreedPricePort;

    public CourseAgreedPriceRecorder(CourseCatalogFinder courseCatalogFinder, CourseAgreedPricePort courseAgreedPricePort) {
        this.courseCatalogFinder = courseCatalogFinder;
        this.courseAgreedPricePort = courseAgreedPricePort;
    }

    Long findPriceVersionIdAgreedNow(Long courseId, Long editionId) {
        return courseAgreedPricePort.findCoursePriceVersionIdChargedNow(courseId, editionId,
                        courseCatalogFinder.findEditionDates(editionId).map(CourseEditionDatesView::startDate).orElse(null))
                .orElse(null);
    }
}
