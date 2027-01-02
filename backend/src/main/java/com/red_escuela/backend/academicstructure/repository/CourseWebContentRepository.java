package com.red_escuela.backend.academicstructure.repository;

import com.red_escuela.backend.academicstructure.entity.CourseWebContent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseWebContentRepository extends JpaRepository<CourseWebContent, Long> {

    boolean existsBySlugAndCourseIdNot(String slug, Long courseId);
}
