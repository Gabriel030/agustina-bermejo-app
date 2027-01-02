package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.CourseNotFoundException;
import com.red_escuela.backend.academicstructure.dto.CourseWebContentResponse;
import com.red_escuela.backend.academicstructure.entity.CourseWebContent;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.academicstructure.repository.CourseWebContentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CourseWebContentReader {

    private final CourseRepository courseRepository;

    private final CourseWebContentRepository webContentRepository;

    public CourseWebContentReader(CourseRepository courseRepository, CourseWebContentRepository webContentRepository) {
        this.courseRepository = courseRepository;
        this.webContentRepository = webContentRepository;
    }

    @Transactional(readOnly = true)
    public CourseWebContentResponse findCourseWebContent(Long courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw new CourseNotFoundException(courseId);
        }
        return CourseWebContentResponse.from(
                webContentRepository.findById(courseId).orElseGet(() -> CourseWebContent.emptyFor(courseId)));
    }
}
