package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.PricedOfferingFinder;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.enrollment.exception.CourseNotAvailableException;
import com.red_escuela.backend.enrollment.exception.ProgramNotAvailableException;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.stereotype.Component;

@Component
public class CatalogAvailabilityGuard {

    private final PricedOfferingFinder pricedOfferingFinder;

    public CatalogAvailabilityGuard(PricedOfferingFinder pricedOfferingFinder) {
        this.pricedOfferingFinder = pricedOfferingFinder;
    }

    public void requireProgramListed(Program program) {
        if (!isListed(program.getStatus(), program.isVisibleInCatalog()) || !pricedOfferingFinder.isProgramPriced(program.getId())) {
            throw new ProgramNotAvailableException(program.getId());
        }
    }

    public void requireCourseListed(Course course) {
        if (!isListed(course.getIsActive(), course.isVisibleInCatalog()) || !pricedOfferingFinder.isCoursePriced(course.getId())) {
            throw new CourseNotAvailableException(course.getId());
        }
    }

    private boolean isListed(StatusType status, boolean visibleInCatalog) {
        return (status == null || status == StatusType.ACTIVE) && visibleInCatalog;
    }
}
