package com.red_escuela.backend.academicstructure.api;

import java.util.stream.Collectors;
import java.util.function.Function;
import java.util.Map;
import java.util.Collection;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Component
@Transactional(readOnly = true)
public class SectionTermEndFinder {

    private final SectionFinder sectionFinder;
    private final CourseSectionTermEndResolver courseSectionTermEndResolver;

    public SectionTermEndFinder(SectionFinder sectionFinder, CourseSectionTermEndResolver courseSectionTermEndResolver) {
        this.sectionFinder = sectionFinder;
        this.courseSectionTermEndResolver = courseSectionTermEndResolver;
    }

    public LocalDate termEndDate(SectionKind kind, Long sectionId) {
        return switch (kind) {
            case PROGRAM -> programTermEndDate(sectionFinder.findProgramSectionEntity(sectionId));
            case COURSE -> courseSectionTermEndResolver.termEndDate(sectionFinder.findCourseSectionEntity(sectionId));
        };
    }

    public LocalDate termStartDate(SectionKind kind, Long sectionId) {
        return switch (kind) {
            case PROGRAM -> programTermStartDate(sectionFinder.findProgramSectionEntity(sectionId));
            case COURSE -> courseSectionTermEndResolver.termStartDate(sectionFinder.findCourseSectionEntity(sectionId));
        };
    }

    public Map<Long, TermPeriodView> findCourseSectionPeriods(Collection<Long> sectionIds) {
        return sectionIds.stream().distinct().collect(Collectors.toMap(Function.identity(),
                id -> courseSectionTermEndResolver.periodOf(sectionFinder.findCourseSectionEntity(id))));
    }

    private LocalDate programTermStartDate(SubjectSection section) {
        AcademicOfferingCycle cycle = section.getAcademicOfferingCycle();
        return (cycle != null ? cycle.getTerm() : section.getTerm()).getStartDate().toLocalDate();
    }

    private LocalDate programTermEndDate(SubjectSection section) {
        AcademicOfferingCycle cycle = section.getAcademicOfferingCycle();
        return (cycle != null ? cycle.getTerm() : section.getTerm()).getEndDate().toLocalDate();
    }
}
