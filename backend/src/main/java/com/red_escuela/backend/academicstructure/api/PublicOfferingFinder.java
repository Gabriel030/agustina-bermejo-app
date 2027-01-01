package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Set;

@Component
@Transactional(readOnly = true)
public class PublicOfferingFinder {

    private final ProgramRepository programRepository;
    private final CourseRepository courseRepository;

    private final PricedOfferingFinder pricedOfferingFinder;

    public PublicOfferingFinder(ProgramRepository programRepository, CourseRepository courseRepository,
                                PricedOfferingFinder pricedOfferingFinder) {
        this.pricedOfferingFinder = pricedOfferingFinder;
        this.programRepository = programRepository;
        this.courseRepository = courseRepository;
    }

    public List<PublicOffering> findPublishedPrograms() {
        List<Program> programs = programRepository.findByVisibleInCatalogTrueAndStatusOrderByNameAscIdAsc(StatusType.ACTIVE);
        Set<Long> priced = pricedOfferingFinder.findPricedProgramIds(programs.stream().map(Program::getId).toList());
        return programs.stream()
                .filter(program -> priced.contains(program.getId()))
                .map(this::offeringOf)
                .toList();
    }

    public List<PublicOffering> findPublishedCourses() {
        List<Course> courses = courseRepository.findByVisibleInCatalogTrueAndIsActiveOrderByNameAscIdAsc(StatusType.ACTIVE);
        Set<Long> priced = pricedOfferingFinder.findPricedCourseIds(courses.stream().map(Course::getId).toList());
        return courses.stream()
                .filter(course -> priced.contains(course.getId()))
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
