package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.CycleSectionRef;
import com.red_escuela.backend.academicstructure.api.InstructorActiveSectionsFinder;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramCohortRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionRepository;
import com.red_escuela.backend.identity.api.StaffSectionLink;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import com.red_escuela.backend.shared.domain.StatusType;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StaffSectionsPortAdapterTest {
    private static final Clock CLOCK = Clock.fixed(LocalDateTime.of(2026, 6, 15, 12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final InstructorActiveSectionsFinder finder = mock(InstructorActiveSectionsFinder.class);
    private final SubjectSectionRepository subjectSections = mock(SubjectSectionRepository.class);
    private final ProgramCohortRepository cohorts = mock(ProgramCohortRepository.class);
    private final StaffSectionsPortAdapter adapter = new StaffSectionsPortAdapter(finder, subjectSections,
            mock(CourseSubjectSectionRepository.class), mock(CourseRepository.class), cohorts, CLOCK);

    @Test
    void marksAsCurrentOnlyTheSectionsStillBeingTaught() {
        CycleSectionRef running = new CycleSectionRef(SectionKind.PROGRAM, 1L, "A", null);
        CycleSectionRef finished = new CycleSectionRef(SectionKind.COURSE, 1L, "B", null);
        when(finder.findActiveSectionsOfPerson(7L, LocalDateTime.now(CLOCK))).thenReturn(List.of(running));
        when(finder.findAllSectionsOfPerson(7L)).thenReturn(List.of(running, running, finished));

        assertThat(adapter.findTeachingSections(7L)).containsExactly(
                new StaffSectionLink(PreceptorTargetKind.SUBJECT_SECTION, 1L, true),
                new StaffSectionLink(PreceptorTargetKind.COURSE_SECTION, 1L, false));
    }

    @Test
    void sectionEndsWhenItIsInactiveOrItsTermIsOver() {
        List<Long> ids = List.of(1L, 2L, 3L);
        List<SubjectSection> sections = List.of(
                section(1L, StatusType.ACTIVE, LocalDateTime.of(2026, 7, 1, 0, 0)),
                section(2L, StatusType.ACTIVE, LocalDateTime.of(2026, 3, 1, 0, 0)),
                section(3L, StatusType.INACTIVE, LocalDateTime.of(2026, 7, 1, 0, 0)));
        when(subjectSections.findAllById(ids)).thenReturn(sections);

        assertThat(adapter.findEndedTargetIds(PreceptorTargetKind.SUBJECT_SECTION, ids))
                .containsExactlyInAnyOrder(2L, 3L);
    }

    @Test
    void cohortEndsWhenItIsDeactivatedOrPastItsExpectedGraduation() {
        List<Long> ids = List.of(1L, 2L, 3L);
        ProgramCohort running = cohort(1L, false, LocalDate.of(2027, 12, 1));
        ProgramCohort graduated = cohort(2L, false, LocalDate.of(2025, 12, 1));
        ProgramCohort deactivated = cohort(3L, true, null);
        when(cohorts.findAllById(ids)).thenReturn(List.of(running, graduated, deactivated));

        assertThat(adapter.findEndedTargetIds(PreceptorTargetKind.PROGRAM_COHORT, ids))
                .containsExactlyInAnyOrder(2L, 3L);
    }

    private SubjectSection section(Long id, StatusType status, LocalDateTime termEnd) {
        Term term = new Term();
        term.setEndDate(termEnd);
        SubjectSection section = new SubjectSection();
        section.setId(id);
        section.setStatus(status);
        section.setTerm(term);
        return section;
    }

    private ProgramCohort cohort(Long id, boolean deactivated, LocalDate expectedGraduationOn) {
        ProgramCohort cohort = new ProgramCohort();
        cohort.setId(id);
        cohort.setExpectedGraduationOn(expectedGraduationOn);
        if (deactivated) {
            cohort.markDeactivated(LocalDateTime.now(CLOCK));
        }
        return cohort;
    }
}
