package com.red_escuela.backend.evaluation.domain;

import com.red_escuela.backend.evaluation.exception.ExamBoardTribunalDuplicateInstructorException;
import com.red_escuela.backend.evaluation.exception.ExamBoardTribunalPresidentRequiredException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExamBoardTribunalCompositionTest {

    @Test
    void aTribunalWithoutPresidentIsRejected() {
        assertThatThrownBy(() -> ExamBoardTribunalComposition.of(null, List.of(2L)))
                .isInstanceOf(ExamBoardTribunalPresidentRequiredException.class);
    }

    @Test
    void thePresidentCannotAlsoBeAMember() {
        assertThatThrownBy(() -> ExamBoardTribunalComposition.of(1L, List.of(2L, 1L)))
                .isInstanceOf(ExamBoardTribunalDuplicateInstructorException.class);
    }

    @Test
    void aMemberCannotBeRepeated() {
        assertThatThrownBy(() -> ExamBoardTribunalComposition.of(1L, List.of(2L, 2L)))
                .isInstanceOf(ExamBoardTribunalDuplicateInstructorException.class);
    }

    @Test
    void aPresidentWithoutMembersIsValid() {
        assertThat(ExamBoardTribunalComposition.of(1L, null).allInstructorIds()).containsExactly(1L);
    }

    @Test
    void assigningThePresidentOfAnEmptyTribunalIsRecordedAsPresidentAssigned() {
        ExamBoardTribunalComposition empty = ExamBoardTribunalComposition.existing(null, List.of());

        List<ExamBoardTribunalPlannedChange> changes = empty.changesTo(ExamBoardTribunalComposition.of(1L, List.of()));

        assertThat(changes).containsExactly(
                new ExamBoardTribunalPlannedChange(ExamBoardTribunalChangeType.PRESIDENT_ASSIGNED, 1L, null));
    }

    @Test
    void replacingThePresidentIsRecordedWithThePreviousOne() {
        ExamBoardTribunalComposition current = ExamBoardTribunalComposition.of(1L, List.of(2L));

        List<ExamBoardTribunalPlannedChange> changes = current.changesTo(ExamBoardTribunalComposition.of(2L, List.of(1L)));

        assertThat(changes).containsExactly(
                new ExamBoardTribunalPlannedChange(ExamBoardTribunalChangeType.PRESIDENT_REPLACED, 2L, 1L));
    }

    @Test
    void addingAndRemovingMembersAreRecordedOneByOne() {
        ExamBoardTribunalComposition current = ExamBoardTribunalComposition.of(1L, List.of(2L));

        List<ExamBoardTribunalPlannedChange> changes = current.changesTo(ExamBoardTribunalComposition.of(1L, List.of(3L)));

        assertThat(changes).containsExactlyInAnyOrder(
                new ExamBoardTribunalPlannedChange(ExamBoardTribunalChangeType.MEMBER_ADDED, 3L, null),
                new ExamBoardTribunalPlannedChange(ExamBoardTribunalChangeType.MEMBER_REMOVED, 2L, null));
    }

    @Test
    void anUnchangedTribunalRecordsNothing() {
        ExamBoardTribunalComposition current = ExamBoardTribunalComposition.of(1L, List.of(2L));

        assertThat(current.changesTo(ExamBoardTribunalComposition.of(1L, List.of(2L)))).isEmpty();
    }
}
