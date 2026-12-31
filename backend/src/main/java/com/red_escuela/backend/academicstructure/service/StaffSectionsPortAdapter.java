package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.CycleSectionRef;
import com.red_escuela.backend.academicstructure.api.InstructorActiveSectionsFinder;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramCohortRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionRepository;
import com.red_escuela.backend.identity.api.StaffSectionLink;
import com.red_escuela.backend.identity.api.StaffSectionsPort;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
@Transactional(readOnly = true)
public class StaffSectionsPortAdapter implements StaffSectionsPort {

    private final InstructorActiveSectionsFinder instructorActiveSectionsFinder;
    private final SubjectSectionRepository subjectSectionRepository;
    private final CourseSubjectSectionRepository courseSectionRepository;
    private final CourseRepository courseRepository;
    private final ProgramCohortRepository programCohortRepository;
    private final Clock clock;

    public StaffSectionsPortAdapter(InstructorActiveSectionsFinder instructorActiveSectionsFinder,
                                    SubjectSectionRepository subjectSectionRepository,
                                    CourseSubjectSectionRepository courseSectionRepository,
                                    CourseRepository courseRepository,
                                    ProgramCohortRepository programCohortRepository,
                                    Clock clock) {
        this.instructorActiveSectionsFinder = instructorActiveSectionsFinder;
        this.subjectSectionRepository = subjectSectionRepository;
        this.courseSectionRepository = courseSectionRepository;
        this.courseRepository = courseRepository;
        this.programCohortRepository = programCohortRepository;
        this.clock = clock;
    }

    @Override
    public List<StaffSectionLink> findTeachingSections(Long personId) {
        Set<CycleSectionRef> current = Set.copyOf(
                instructorActiveSectionsFinder.findActiveSectionsOfPerson(personId, LocalDateTime.now(clock)));
        return instructorActiveSectionsFinder.findAllSectionsOfPerson(personId).stream()
                .distinct()
                .map(section -> new StaffSectionLink(targetKind(section.kind()), section.id(), current.contains(section)))
                .toList();
    }

    @Override
    public Set<Long> findEndedTargetIds(PreceptorTargetKind kind, Collection<Long> targetIds) {
        LocalDateTime now = LocalDateTime.now(clock);
        return switch (kind) {
            case SUBJECT_SECTION -> subjectSectionRepository.findAllById(targetIds).stream()
                    .filter(section -> hasEnded(section.getStatus(), section.getTerm(), now))
                    .map(section -> section.getId())
                    .collect(Collectors.toSet());
            case COURSE_SECTION -> courseSectionRepository.findAllById(targetIds).stream()
                    .filter(section -> hasEnded(section.getStatus(), section.getTerm(), now))
                    .map(section -> section.getId())
                    .collect(Collectors.toSet());
            case COURSE -> StreamSupport.stream(courseRepository.findAllById(targetIds).spliterator(), false)
                    .filter(course -> hasEnded(course.getIsActive(), course.getTerm(), now))
                    .map(course -> course.getId())
                    .collect(Collectors.toSet());
            case PROGRAM_COHORT -> endedCohortIds(targetIds, now.toLocalDate());
        };
    }

    private Set<Long> endedCohortIds(Collection<Long> ids, LocalDate today) {
        return programCohortRepository.findAllById(ids).stream()
                .filter(cohort -> cohort.isDeactivated()
                        || cohort.getExpectedGraduationOn() != null && cohort.getExpectedGraduationOn().isBefore(today))
                .map(cohort -> cohort.getId())
                .collect(Collectors.toSet());
    }

    private boolean hasEnded(StatusType status, Term term, LocalDateTime now) {
        return status != StatusType.ACTIVE || term.getEndDate() != null && !term.getEndDate().isAfter(now);
    }

    private PreceptorTargetKind targetKind(SectionKind kind) {
        return kind == SectionKind.PROGRAM ? PreceptorTargetKind.SUBJECT_SECTION : PreceptorTargetKind.COURSE_SECTION;
    }
}
