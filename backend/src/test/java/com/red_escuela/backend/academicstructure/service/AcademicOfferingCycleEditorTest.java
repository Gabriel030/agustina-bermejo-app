package com.red_escuela.backend.academicstructure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.exception.CycleAlreadyInProgressException;
import com.red_escuela.backend.academicstructure.exception.CycleHasSectionsException;
import com.red_escuela.backend.academicstructure.exception.CycleNotEditableException;
import com.red_escuela.backend.academicstructure.repository.AcademicOfferingCycleRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionRepository;
import com.red_escuela.backend.academicstructure.repository.TermRepository;
import com.red_escuela.backend.identity.entity.Person;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AcademicOfferingCycleEditorTest {

    private static final Long CYCLE_ID = 5L;
    private static final Long OLD_TERM_ID = 10L;
    private static final Long NEW_TERM_ID = 11L;
    private static final Long PROGRAM_ID = 3L;

    private AcademicOfferingCycleRepository cycleRepository;
    private SubjectSectionRepository subjectSectionRepository;
    private CourseSubjectSectionRepository courseSectionRepository;
    private TermRepository termRepository;
    private AcademicOfferingCycleEditor editor;
    private AcademicOfferingCycle cycle;
    private Term newTerm;

    @BeforeEach
    void setUp() {
        cycleRepository = mock(AcademicOfferingCycleRepository.class);
        subjectSectionRepository = mock(SubjectSectionRepository.class);
        courseSectionRepository = mock(CourseSubjectSectionRepository.class);
        termRepository = mock(TermRepository.class);
        editor = new AcademicOfferingCycleEditor(cycleRepository, subjectSectionRepository, courseSectionRepository,
                termRepository, mock(HolidayYearGuard.class), mock(TermOfferingGuard.class), java.util.List.of());
        Term oldTerm = termWithId(OLD_TERM_ID);
        newTerm = termWithId(NEW_TERM_ID);
        Program program = new Program();
        program.setId(PROGRAM_ID);
        cycle = cycleWith(CYCLE_ID, oldTerm, AcademicOfferingCycleStatus.DRAFT);
        cycle.setProgram(program);
        when(cycleRepository.findByIdForUpdate(CYCLE_ID)).thenReturn(Optional.of(cycle));
        when(subjectSectionRepository.findByAcademicOfferingCycleId(CYCLE_ID)).thenReturn(List.of());
        when(courseSectionRepository.findByAcademicOfferingCycleId(CYCLE_ID)).thenReturn(List.of());
        when(termRepository.findById(NEW_TERM_ID)).thenReturn(Optional.of(newTerm));
        when(cycleRepository.findByProgramIdOrderByCreatedAtDesc(PROGRAM_ID)).thenReturn(List.of(cycle));
        when(cycleRepository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void draftCycleWithoutSectionsChangesItsTerm() {
        editor.changeTerm(CYCLE_ID, NEW_TERM_ID);

        assertThat(cycle.getTerm()).isSameAs(newTerm);
    }

    @Test
    void changingTheTermToOneWithAnotherLiveCycleOfTheSameProgramIsRejected() {
        AcademicOfferingCycle other = cycleWith(99L, newTerm, AcademicOfferingCycleStatus.APPROVED);
        when(cycleRepository.findByProgramIdOrderByCreatedAtDesc(PROGRAM_ID)).thenReturn(List.of(cycle, other));

        assertThatThrownBy(() -> editor.changeTerm(CYCLE_ID, NEW_TERM_ID))
                .isInstanceOf(CycleAlreadyInProgressException.class);
        assertThat(cycle.getTerm().getId()).isEqualTo(OLD_TERM_ID);
    }

    @Test
    void changingTheTermToOneWhoseOtherCycleWasRejectedIsAllowed() {
        AcademicOfferingCycle rejected = cycleWith(99L, newTerm, AcademicOfferingCycleStatus.REJECTED);
        when(cycleRepository.findByProgramIdOrderByCreatedAtDesc(PROGRAM_ID)).thenReturn(List.of(cycle, rejected));

        editor.changeTerm(CYCLE_ID, NEW_TERM_ID);

        assertThat(cycle.getTerm()).isSameAs(newTerm);
    }

    @Test
    void cycleWithSectionsCannotChangeItsTerm() {
        when(subjectSectionRepository.findByAcademicOfferingCycleId(CYCLE_ID)).thenReturn(List.of(new SubjectSection()));

        assertThatThrownBy(() -> editor.changeTerm(CYCLE_ID, NEW_TERM_ID)).isInstanceOf(CycleHasSectionsException.class);
    }

    @Test
    void cycleOutsideDraftCannotChangeItsTerm() {
        cycle.setStatus(AcademicOfferingCycleStatus.PENDING_APPROVAL);

        assertThatThrownBy(() -> editor.changeTerm(CYCLE_ID, NEW_TERM_ID)).isInstanceOf(CycleNotEditableException.class);
    }

    @Test
    void draftCycleWithoutSectionsIsDeleted() {
        editor.delete(CYCLE_ID);

        verify(cycleRepository).delete(cycle);
    }

    @Test
    void cycleWithSectionsIsNotDeleted() {
        when(subjectSectionRepository.findByAcademicOfferingCycleId(CYCLE_ID)).thenReturn(List.of(new SubjectSection()));

        assertThatThrownBy(() -> editor.delete(CYCLE_ID)).isInstanceOf(CycleHasSectionsException.class);
        verify(cycleRepository, never()).delete(any());
    }

    @Test
    void rejectedCycleIsNotDeleted() {
        cycle.setStatus(AcademicOfferingCycleStatus.REJECTED);

        assertThatThrownBy(() -> editor.delete(CYCLE_ID)).isInstanceOf(CycleNotEditableException.class);
        verify(cycleRepository, never()).delete(any());
    }

    private static Term termWithId(Long id) {
        Term term = new Term();
        term.setId(id);
        return term;
    }

    private static Person author() {
        Person person = new Person();
        person.setName("Ana");
        person.setLastname("Pérez");
        return person;
    }

    private static AcademicOfferingCycle cycleWith(Long id, Term term, AcademicOfferingCycleStatus status) {
        AcademicOfferingCycle cycle = new AcademicOfferingCycle();
        cycle.setId(id);
        cycle.setTerm(term);
        cycle.setStatus(status);
        cycle.setCreatedBy(author());
        cycle.setCreatedAt(LocalDateTime.of(2026, 12, 1, 9, 0));
        return cycle;
    }
}
