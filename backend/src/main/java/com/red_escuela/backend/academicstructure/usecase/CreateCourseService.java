package com.red_escuela.backend.academicstructure.usecase;

import com.red_escuela.backend.academicstructure.service.CourseEditionAvailabilityReader;
import com.red_escuela.backend.academicstructure.dto.CourseResponse;
import com.red_escuela.backend.academicstructure.dto.CreateCourseRequest;
import com.red_escuela.backend.academicstructure.service.CourseService;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateCourseService implements CreateCourseUseCase {

    private final CourseService courseService;

    private final CourseEditionAvailabilityReader availabilityReader;
    public CreateCourseService(CourseService courseService,
            CourseEditionAvailabilityReader availabilityReader) {
        this.availabilityReader = availabilityReader;
        this.courseService = courseService;
    }

    @Override
    public CourseResponse execute(CreateCourseRequest request) {
        return availabilityReader.addAvailability(CourseResponse.from(courseService.create(request)));
    }
}
