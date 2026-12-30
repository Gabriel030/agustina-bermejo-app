package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.AcademicReferenceFinder;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardAudit;
import com.red_escuela.backend.evaluation.entity.ExamBoardAuditAction;
import com.red_escuela.backend.evaluation.entity.ExamBoardInstructor;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.exception.ExamBoardClosedException;
import com.red_escuela.backend.evaluation.exception.ExamBoardHasGradesException;
import com.red_escuela.backend.evaluation.exception.ExamBoardTribunalInstructorNotQualifiedException;
import com.red_escuela.backend.evaluation.exception.ExamBoardTribunalMemberAlreadyAssignedException;
import com.red_escuela.backend.evaluation.exception.LastExamBoardTribunalMemberException;
import com.red_escuela.backend.evaluation.exception.NotExamBoardTribunalMemberException;
import com.red_escuela.backend.evaluation.repository.ExamBoardAuditRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.evaluation.repository.GradeItemRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.academicstructure.api.InstructorFinder;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.testsupport.TermFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExamBoardTribunalEditorTest {

    private final ExamBoardRepository examBoardRepository = mock(ExamBoardRepository.class);
    private final GradeItemRepository gradeItemRepository = mock(GradeItemRepository.class);
    private final InstructorFinder instructorFinder = mock(InstructorFinder.class);
    private final AcademicReferenceFinder academicReferenceFinder = mock(AcademicReferenceFinder.class);
    private final ExamBoardAuditRepository auditRepository = mock(ExamBoardAuditRepository.class);
    private final CurrentActorFinder actorFinder = mock(CurrentActorFinder.class);
    private final ExamBoardTribunalEditor editor = new ExamBoardTribunalEditor(examBoardRepository,
            new ExamBoardChangeChecker(mock(ExamBoardRegistrationRepository.class), gradeItemRepository),
            new ExamBoardTribunalMemberValidator(instructorFinder), academicReferenceFinder, auditRepository, actorFinder,
            Clock.fixed(Instant.parse("2026-12-24T10:00:00Z"), ZoneOffset.UTC));

    private ExamBoard board;

    @BeforeEach
    void setUp() {
        Subject subject = new Subject();
        subject.setId(8L);
        board = new ExamBoard();
        board.setId(5L);
        board.setSubject(subject);
        board.setTerm(TermFixtures.newTerm());
        board.setExamDate(LocalDateTime.of(2027, 2, 10, 18, 0));
        board.setStatus(ExamBoardStatus.SCHEDULED);
        board.setTribunal(new ArrayList<>(List.of(member(1L), member(2L))));
        when(examBoardRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(board));
        when(actorFinder.currentPersonId()).thenReturn(77L);
        when(instructorFinder.isActive(3L)).thenReturn(true);
        when(instructorFinder.teachesSubject(3L, 8L)).thenReturn(true);
        when(academicReferenceFinder.findInstructor(3L)).thenReturn(instructor(3L));
    }

    @Test
    void removingAMemberLeavesTheRestOfTheTribunalAndAuditsIt() {
        editor.remove(5L, 1L);

        assertThat(tribunalIds()).containsExactly(2L);
        ArgumentCaptor<ExamBoardAudit> audit = ArgumentCaptor.forClass(ExamBoardAudit.class);
        verify(auditRepository).save(audit.capture());
        assertThat(audit.getValue().getAction()).isEqualTo(ExamBoardAuditAction.TRIBUNAL_MEMBER_REMOVED);
        assertThat(audit.getValue().getActorPersonId()).isEqualTo(77L);
        assertThat(audit.getValue().getDetail()).isEqualTo("1");
        assertThat(audit.getValue().getOccurredAt()).isEqualTo(LocalDateTime.of(2026, 12, 24, 10, 0));
    }

    @Test
    void removingTheOnlyMemberIsRejected() {
        board.setTribunal(new ArrayList<>(List.of(member(1L))));

        assertThatThrownBy(() -> editor.remove(5L, 1L)).isInstanceOf(LastExamBoardTribunalMemberException.class);
        assertThat(tribunalIds()).containsExactly(1L);
        verify(auditRepository, never()).save(any());
    }

    @Test
    void removingSomeoneWhoIsNotInTheTribunalIsRejected() {
        assertThatThrownBy(() -> editor.remove(5L, 9L)).isInstanceOf(NotExamBoardTribunalMemberException.class);
    }

    @Test
    void aBoardThatIsNotScheduledKeepsItsTribunal() {
        board.setStatus(ExamBoardStatus.CLOSED);

        assertThatThrownBy(() -> editor.remove(5L, 1L)).isInstanceOf(ExamBoardClosedException.class);
        assertThatThrownBy(() -> editor.replace(5L, 1L, 3L)).isInstanceOf(ExamBoardClosedException.class);
        assertThat(tribunalIds()).containsExactly(1L, 2L);
    }

    @Test
    void aBoardWithGradesKeepsItsTribunal() {
        when(gradeItemRepository.findByExamBoardId(5L)).thenReturn(List.of(new GradeItem()));

        assertThatThrownBy(() -> editor.remove(5L, 1L)).isInstanceOf(ExamBoardHasGradesException.class);
        assertThatThrownBy(() -> editor.replace(5L, 1L, 3L)).isInstanceOf(ExamBoardHasGradesException.class);
        assertThat(tribunalIds()).containsExactly(1L, 2L);
    }

    @Test
    void replacingAMemberSwapsItForTheQualifiedInstructorAndAuditsIt() {
        editor.replace(5L, 1L, 3L);

        assertThat(tribunalIds()).containsExactlyInAnyOrder(2L, 3L);
        ArgumentCaptor<ExamBoardAudit> audit = ArgumentCaptor.forClass(ExamBoardAudit.class);
        verify(auditRepository).save(audit.capture());
        assertThat(audit.getValue().getAction()).isEqualTo(ExamBoardAuditAction.TRIBUNAL_MEMBER_REPLACED);
        assertThat(audit.getValue().getDetail()).isEqualTo("1->3");
    }

    @Test
    void replacingWithAnInstructorWhoDoesNotTeachTheSubjectIsRejected() {
        when(instructorFinder.teachesSubject(3L, 8L)).thenReturn(false);

        assertThatThrownBy(() -> editor.replace(5L, 1L, 3L)).isInstanceOf(ExamBoardTribunalInstructorNotQualifiedException.class);
        assertThat(tribunalIds()).containsExactly(1L, 2L);
    }

    @Test
    void replacingWithAnInstructorAlreadyInTheTribunalIsRejected() {
        assertThatThrownBy(() -> editor.replace(5L, 1L, 2L)).isInstanceOf(ExamBoardTribunalMemberAlreadyAssignedException.class);
    }

    private List<Long> tribunalIds() {
        return board.getTribunal().stream().map(assignment -> assignment.getInstructor().getId()).toList();
    }

    private ExamBoardInstructor member(Long instructorId) {
        ExamBoardInstructor assignment = new ExamBoardInstructor();
        assignment.setExamBoard(board);
        assignment.setInstructor(instructor(instructorId));
        return assignment;
    }

    private Instructor instructor(Long id) {
        Instructor instructor = new Instructor();
        instructor.setId(id);
        Person person = new Person();
        person.setName("Docente");
        person.setLastname(String.valueOf(id));
        instructor.setPerson(person);
        return instructor;
    }
}
