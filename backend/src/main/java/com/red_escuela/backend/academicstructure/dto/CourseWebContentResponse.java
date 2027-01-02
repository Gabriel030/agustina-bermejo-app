package com.red_escuela.backend.academicstructure.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.academicstructure.entity.CourseWebContent;
import java.util.List;

public record CourseWebContentResponse(
        @Schema(nullable = true) String tagline,
        @Schema(nullable = true) String slug,
        boolean featured,
        boolean showSeats,
        @Schema(nullable = true) String howItIsStudied,
        @Schema(nullable = true) String practicePlaces,
        @Schema(nullable = true) String planNote,
        List<CourseWebFaqDto> faqs,
        List<CourseWebBlockDto> sections) {

    public static CourseWebContentResponse from(CourseWebContent content) {
        return new CourseWebContentResponse(
                content.getTagline(),
                content.getSlug(),
                content.isFeatured(),
                content.isShowSeats(),
                content.getHowItIsStudied(),
                content.getPracticePlaces(),
                content.getPlanNote(),
                content.getFaqs().stream().map(faq -> new CourseWebFaqDto(faq.question(), faq.answer())).toList(),
                content.sectionsInDisplayOrder().stream()
                        .map(section -> new CourseWebBlockDto(section.key(), section.visible())).toList());
    }
}
