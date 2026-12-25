package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardAudit;
import com.red_escuela.backend.evaluation.entity.ExamBoardAuditAction;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistrationStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.exception.ExamBoardCapacityBelowRegisteredException;
import com.red_escuela.backend.evaluation.exception.ExamBoardClosedException;
import com.red_escuela.backend.evaluation.exception.ExamBoardFullException;
import com.red_escuela.backend.evaluation.repository.ExamBoardAuditRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.testsupport.TermFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExamBoardCapacityKeeperTest {

    private final ExamBoardRepository examBoardRepository = mock(ExamBoardRepository.class);
    private final ExamBoardRegistrationRepository registrationRepository = mock(ExamBoardRegistrationRepository.class);
    private final ExamBoardAuditRepository auditRepository = mock(ExamBoardAuditRepository.class);
    private final CurrentActorFinder actorFinder = mock(CurrentActorFinder.class);
    private final ExamBoardCapacityKeeper keeper = new ExamBoardCapacityKeeper(examBoardRepository, registrationRepository, auditRepository,
            actorFinder, Clock.fixed(Instant.parse("2026-12-24T10:00:00Z"), ZoneOffset.UTC));

    private ExamBoard board;

    @BeforeEach
    void setUp() {
        board = new ExamBoard();
        board.setId(5L);
        board.setTerm(TermFixtures.newTerm());
        board.setStatus(ExamBoardStatus.SCHEDULED);
        when(examBoardRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(board));
        when(examBoardRepository.save(any(ExamBoard.class))).thenAnswer(call -> call.getArgument(0));
        when(actorFinder.currentPersonId()).thenReturn(77L);
    }

    @Test
    void aBoardWithoutCapacityAlwaysHasRoom() {
        registered(500);

        assertThatCode(() -> keeper.requireRoom(5L)).doesNotThrowAnyException();
    }

    @Test
    void aBoardWithFreeSeatsHasRoom() {
        board.setCapacity(30);
        registered(29);

        assertThatCode(() -> keeper.requireRoom(5L)).doesNotThrowAnyException();
    }

    @Test
    void aFullBoardRejectsTheNextRegistration() {
        board.setCapacity(30);
        registered(30);

        assertThatThrownBy(() -> keeper.requireRoom(5L)).isInstanceOf(ExamBoardFullException.class);
    }

    @Test
    void changingTheCapacityStoresItAndAuditsTheChange() {
        board.setCapacity(30);
        registered(10);

        keeper.change(5L, 20);

        assertThat(board.getCapacity()).isEqualTo(20);
        ArgumentCaptor<ExamBoardAudit> audit = ArgumentCaptor.forClass(ExamBoardAudit.class);
        verify(auditRepository).save(audit.capture());
        assertThat(audit.getValue().getAction()).isEqualTo(ExamBoardAuditAction.CAPACITY_CHANGED);
        assertThat(audit.getValue().getDetail()).isEqualTo("30->20");
        assertThat(audit.getValue().getActorPersonId()).isEqualTo(77L);
        assertThat(audit.getValue().getOccurredAt()).isEqualTo(LocalDateTime.of(2026, 12, 24, 10, 0));
    }

    @Test
    void theCapacityCanDropToExactlyTheRegisteredCount() {
        registered(10);

        keeper.change(5L, 10);

        assertThat(board.getCapacity()).isEqualTo(10);
    }

    @Test
    void theCapacityCannotDropBelowTheRegisteredCount() {
        board.setCapacity(30);
        registered(10);

        assertThatThrownBy(() -> keeper.change(5L, 9)).isInstanceOf(ExamBoardCapacityBelowRegisteredException.class);
        assertThat(board.getCapacity()).isEqualTo(30);
    }

    @Test
    void clearingTheCapacityRemovesTheLimit() {
        board.setCapacity(30);
        registered(40);

        keeper.change(5L, null);

        assertThat(board.getCapacity()).isNull();
    }

    @Test
    void aBoardThatIsNotScheduledKeepsItsCapacity() {
        board.setStatus(ExamBoardStatus.CLOSED);

        assertThatThrownBy(() -> keeper.change(5L, 20)).isInstanceOf(ExamBoardClosedException.class);
    }

    private void registered(long count) {
        when(registrationRepository.countByExamBoardIdAndStatus(5L, ExamBoardRegistrationStatus.REGISTERED)).thenReturn(count);
    }
}
