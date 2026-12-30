package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Component
@Transactional(readOnly = true)
public class PublicOfferingFinder {

    private final ProgramRepository programRepository;
    private final CourseRepository courseRepository;

    public PublicOfferingFinder(ProgramRepository programRepository, CourseRepository courseRepository) {
        this.programRepository = programRepository;
        this.courseRepository = courseRepository;
    }

    public List<PublicOffering> findPublishedPrograms() {
        return programRepository.findByVisibleInCatalogTrueAndStatusOrderByNameAscIdAsc(StatusType.ACTIVE).stream()
                .map(this::offeringOf)
                .toList();
    }

    public List<PublicOffering> findPublishedCourses() {
        return courseRepository.findByVisibleInCatalogTrueAndIsActiveOrderByNameAscIdAsc(StatusType.ACTIVE).stream()
                .map(this::offeringOf)
                .toList();
    }

    private PublicOffering offeringOf(Program program) {
        return new PublicOffering(program.getId(), program.getName(), nameOf(program.getCatalogArea()),
                nameOf(program.getTeachingMode()), program.getImagePath());
    }

    private PublicOffering offeringOf(Course course) {
        return new PublicOffering(course.getId(), course.getName(), nameOf(course.getCatalogArea()),
                nameOf(course.getTeachingMode()), course.getImagePath());
    }

    private static String nameOf(Enum<?> value) {
        return value == null ? null : value.name();
    }
}
