package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.dto.CourseResponse;
import org.springframework.stereotype.Service;

@Service
public class CourseDetailReader {

    private final CourseService courseService;
    private final CourseEditionAvailabilityReader availabilityReader;

    public CourseDetailReader(CourseService courseService, CourseEditionAvailabilityReader availabilityReader) {
        this.courseService = courseService;
        this.availabilityReader = availabilityReader;
    }

    public CourseResponse read(Long courseId) {
        return availabilityReader.addAvailability(CourseResponse.from(courseService.get(courseId)));
    }
}
