package com.red_escuela.backend.academicstructure.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "course_web_content")
public class CourseWebContent {
    @Id
    @Column(name = "course_id")
    private Long courseId;

    @Column(name = "tagline", length = 160)
    private String tagline;

    @Column(name = "slug", length = 80)
    private String slug;

    @Column(name = "featured", nullable = false)
    private boolean featured;

    @Column(name = "show_seats", nullable = false)
    private boolean showSeats;

    @Column(name = "how_it_is_studied", length = 2000)
    private String howItIsStudied;

    @Column(name = "practice_places", length = 500)
    private String practicePlaces;

    @Column(name = "plan_note", length = 500)
    private String planNote;

    @Builder.Default
    @ElementCollection
    @CollectionTable(name = "course_web_faq", joinColumns = @JoinColumn(name = "course_id"))
    @OrderColumn(name = "position")
    private List<CourseWebFaq> faqs = new ArrayList<>();

    @Builder.Default
    @ElementCollection
    @CollectionTable(name = "course_web_section", joinColumns = @JoinColumn(name = "course_id"))
    @OrderColumn(name = "position")
    private List<CourseWebBlock> sections = new ArrayList<>();

    public static CourseWebContent emptyFor(Long courseId) {
        return CourseWebContent.builder().courseId(courseId).build();
    }

    public List<CourseWebBlock> sectionsInDisplayOrder() {
        var ordered = new ArrayList<>(sections);
        Arrays.stream(CourseWebBlockKey.values())
                .filter(key -> ordered.stream().noneMatch(section -> section.key() == key))
                .forEach(key -> ordered.add(new CourseWebBlock(key, true)));
        return ordered;
    }

    public void replaceFaqs(List<CourseWebFaq> replacement) {
        faqs.clear();
        faqs.addAll(replacement);
    }

    public void replaceSections(List<CourseWebBlock> replacement) {
        sections.clear();
        sections.addAll(replacement);
    }
}
