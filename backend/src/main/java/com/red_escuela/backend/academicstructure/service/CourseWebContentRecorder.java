package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.CourseNotFoundException;
import com.red_escuela.backend.academicstructure.dto.CourseWebContentResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateCourseWebContentRequest;
import com.red_escuela.backend.academicstructure.entity.CourseWebContent;
import com.red_escuela.backend.academicstructure.entity.CourseWebFaq;
import com.red_escuela.backend.academicstructure.entity.CourseWebBlock;
import com.red_escuela.backend.academicstructure.exception.CourseWebSlugTakenException;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.academicstructure.repository.CourseWebContentRepository;
import org.springframework.stereotype.Component;
import java.util.LinkedHashMap;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CourseWebContentRecorder {

    private final CourseRepository courseRepository;

    private final CourseWebContentRepository webContentRepository;

    public CourseWebContentRecorder(CourseRepository courseRepository, CourseWebContentRepository webContentRepository) {
        this.courseRepository = courseRepository;
        this.webContentRepository = webContentRepository;
    }

    @Transactional
    public CourseWebContentResponse recordCourseWebContent(Long courseId, UpdateCourseWebContentRequest request) {
        if (!courseRepository.existsById(courseId)) {
            throw new CourseNotFoundException(courseId);
        }
        var slug = blankToNull(request.slug());
        if (slug != null && webContentRepository.existsBySlugAndCourseIdNot(slug, courseId)) {
            throw new CourseWebSlugTakenException(slug);
        }
        var content = webContentRepository.findById(courseId).orElseGet(() -> CourseWebContent.emptyFor(courseId));
        content.setTagline(blankToNull(request.tagline()));
        content.setSlug(slug);
        content.setFeatured(request.featured());
        content.setShowSeats(request.showSeats());
        content.setHowItIsStudied(blankToNull(request.howItIsStudied()));
        content.setPracticePlaces(blankToNull(request.practicePlaces()));
        content.setPlanNote(blankToNull(request.planNote()));
        content.replaceFaqs(request.faqs().stream()
                .map(faq -> new CourseWebFaq(faq.question().strip(), faq.answer().strip())).toList());
        var sections = new LinkedHashMap<Object, CourseWebBlock>();
        request.sections().forEach(section ->
                sections.putIfAbsent(section.key(), new CourseWebBlock(section.key(), section.visible())));
        content.replaceSections(sections.values().stream().toList());
        return CourseWebContentResponse.from(webContentRepository.save(content));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
