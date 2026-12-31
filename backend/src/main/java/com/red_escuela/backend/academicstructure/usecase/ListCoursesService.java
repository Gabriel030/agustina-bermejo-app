package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.service.CourseEditionAvailabilityReader;
import com.red_escuela.backend.academicstructure.dto.CourseResponse;
import com.red_escuela.backend.academicstructure.domain.CatalogArea;
import com.red_escuela.backend.shared.domain.StatusType;
import java.util.List;
import com.red_escuela.backend.academicstructure.service.CourseService;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListCoursesService implements ListCoursesUseCase {

    private final CourseService courseService;

    private final CourseEditionAvailabilityReader availabilityReader;
    public ListCoursesService(CourseService courseService,
            CourseEditionAvailabilityReader availabilityReader) {
        this.availabilityReader = availabilityReader;
        this.courseService = courseService;
    }

    @Override
    public List<CourseResponse> execute(StatusType status, Boolean visibleInCatalog, CatalogArea area) {
        return availabilityReader.addAvailability(
                courseService.list(status, visibleInCatalog, area).stream().map(CourseResponse::from).toList());
    }
}
