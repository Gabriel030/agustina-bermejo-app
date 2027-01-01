package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.identity.events.OrphanedPreceptorAssignment;
import com.red_escuela.backend.identity.api.PreceptorCoverageFinder;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.events.PreceptorWithdrawnEvent;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.specialist.SessionRevoker;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.domain.StatusType;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;

import static com.red_escuela.backend.identity.usecase.staff.StaffTestFixtures.personWithRoles;
import static com.red_escuela.backend.identity.usecase.staff.StaffTestFixtures.policyActingAs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WithdrawStaffServiceTest {

    private static final Long TARGET_ID = 60L;

    private final PersonRepository personRepository = mock(PersonRepository.class);
    private final SessionRevoker sessionRevoker = mock(SessionRevoker.class);
    private final AuditTrail auditTrail = mock(AuditTrail.class);
    private final PreceptorCoverageFinder preceptorCoverageFinder = mock(PreceptorCoverageFinder.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);

    private WithdrawStaffService serviceActingAs(String actorRole) {
        return new WithdrawStaffService(new com.red_escuela.backend.identity.service.WithdrawStaffTransaction(personRepository,
                policyActingAs(actorRole), sessionRevoker, auditTrail, preceptorCoverageFinder, eventPublisher,
                mock(com.red_escuela.backend.identity.specialist.PersonPermissionArchiver.class)));
    }

    private Person target(StatusType status, String... roles) {
        Person person = personWithRoles(TARGET_ID, status, roles);
        when(personRepository.findByIdForUpdate(TARGET_ID)).thenReturn(Optional.of(person));
        return person;
    }

    @Test
    void administrativeWithdrawsATeacherAndRevokesTheirSessions() {
        Person teacher = target(StatusType.ACTIVE, "DOCENTE");

        serviceActingAs("ADMINISTRATIVO").withdraw(TARGET_ID);

        assertThat(teacher.getStatus()).isEqualTo(StatusType.INACTIVE);
        InOrder order = inOrder(personRepository, sessionRevoker);
        order.verify(personRepository).save(teacher);
        order.verify(sessionRevoker).revokeAllSessions(teacher);
    }

    @Test
    void administrativeWithdrawsAPreceptor() {
        Person preceptor = target(StatusType.ACTIVE, "PRECEPTOR");

        serviceActingAs("ADMINISTRATIVO").withdraw(TARGET_ID);

        assertThat(preceptor.getStatus()).isEqualTo(StatusType.INACTIVE);
    }

    @Test
    void directorWithdrawsAnAdministrativeAndRevokesTheirSessions() {
        Person administrative = target(StatusType.ACTIVE, "ADMINISTRATIVO");

        serviceActingAs("DIRECTOR").withdraw(TARGET_ID);

        assertThat(administrative.getStatus()).isEqualTo(StatusType.INACTIVE);
        verify(sessionRevoker).revokeAllSessions(administrative);
    }

    @Test
    void withdrawalRecordsAnAuditEntryForTheWithdrawnPersonAfterRevokingSessions() {
        Person teacher = target(StatusType.ACTIVE, "DOCENTE");

        serviceActingAs("ADMINISTRATIVO").withdraw(TARGET_ID);

        InOrder order = inOrder(sessionRevoker, auditTrail);
        order.verify(sessionRevoker).revokeAllSessions(teacher);
        order.verify(auditTrail).record(new AuditRecord(AuditAction.STAFF_WITHDRAWN, AuditEntityType.PERSON,
                TARGET_ID, null, "INACTIVE", null));
    }


    @Test
    void withdrawingAnUnknownPersonFailsWithNotFound() {
        when(personRepository.findByIdForUpdate(TARGET_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> serviceActingAs("DIRECTOR").withdraw(TARGET_ID))
                .isInstanceOf(PersonNotFoundException.class);
        verify(personRepository, never()).save(any());
        verify(sessionRevoker, never()).revokeAllSessions(any());
        verify(auditTrail, never()).record(any());
    }

    @Test
    void withdrawingAPersonWithoutStaffRoleFailsWithNotFoundAndKeepsThemActive() {
        Person student = target(StatusType.ACTIVE, "ALUMNO");

        assertThatThrownBy(() -> serviceActingAs("DIRECTOR").withdraw(TARGET_ID))
                .isInstanceOf(PersonNotFoundException.class);
        assertThat(student.getStatus()).isEqualTo(StatusType.ACTIVE);
        verify(sessionRevoker, never()).revokeAllSessions(any());
        verify(auditTrail, never()).record(any());
    }

    @Test
    void administrativeCannotWithdrawAnotherAdministrative() {
        Person administrative = target(StatusType.ACTIVE, "ADMINISTRATIVO");

        assertThatThrownBy(() -> serviceActingAs("ADMINISTRATIVO").withdraw(TARGET_ID))
                .isInstanceOf(PersonNotFoundException.class);
        assertThat(administrative.getStatus()).isEqualTo(StatusType.ACTIVE);
        verify(personRepository, never()).save(any());
        verify(sessionRevoker, never()).revokeAllSessions(any());
        verify(auditTrail, never()).record(any());
    }

    @Test
    void directorWithdrawsATeacher() {
        Person teacher = target(StatusType.ACTIVE, "DOCENTE");

        serviceActingAs("DIRECTOR").withdraw(TARGET_ID);

        assertThat(teacher.getStatus()).isEqualTo(StatusType.INACTIVE);
        verify(sessionRevoker).revokeAllSessions(teacher);
    }

    @Test
    void aTeacherActorCannotWithdrawAnyone() {
        target(StatusType.ACTIVE, "PRECEPTOR");

        assertThatThrownBy(() -> serviceActingAs("DOCENTE").withdraw(TARGET_ID))
                .isInstanceOf(PersonNotFoundException.class);
    }

    @Test
    void withdrawingAnAlreadyInactiveStaffMemberKeepsThemInactiveAndRevokesSessionsAgain() {
        Person teacher = target(StatusType.INACTIVE, "DOCENTE");

        serviceActingAs("ADMINISTRATIVO").withdraw(TARGET_ID);

        assertThat(teacher.getStatus()).isEqualTo(StatusType.INACTIVE);
        verify(sessionRevoker).revokeAllSessions(teacher);
    }

    @Test
    void withdrawingAPreceptorWithAssignmentsPublishesASingleEventWithAllOfThem() {
        Person preceptor = target(StatusType.ACTIVE, "PRECEPTOR");
        preceptor.setName("Marta");
        preceptor.setLastname("Gomez");
        List<OrphanedPreceptorAssignment> orphaned = List.of(
                new OrphanedPreceptorAssignment(1L, TARGET_ID, PreceptorTargetKind.COURSE_SECTION, 11L),
                new OrphanedPreceptorAssignment(2L, TARGET_ID, PreceptorTargetKind.PROGRAM_COHORT, 12L),
                new OrphanedPreceptorAssignment(3L, TARGET_ID, PreceptorTargetKind.SUBJECT_SECTION, 13L));
        when(preceptorCoverageFinder.orphanedAssignmentsOf(TARGET_ID)).thenReturn(orphaned);

        serviceActingAs("ADMINISTRATIVO").withdraw(TARGET_ID);

        ArgumentCaptor<PreceptorWithdrawnEvent> published = ArgumentCaptor.forClass(PreceptorWithdrawnEvent.class);
        verify(eventPublisher).publishEvent(published.capture());
        assertThat(published.getValue().personId()).isEqualTo(TARGET_ID);
        assertThat(published.getValue().preceptorName()).isEqualTo("Marta Gomez");
        assertThat(published.getValue().orphanedAssignments()).containsExactlyElementsOf(orphaned);
        assertThat(published.getValue().eventId()).isNotNull();
    }

    @Test
    void withdrawingAPreceptorWithoutAssignmentsPublishesNoEvent() {
        target(StatusType.ACTIVE, "PRECEPTOR");
        when(preceptorCoverageFinder.orphanedAssignmentsOf(TARGET_ID)).thenReturn(List.of());

        serviceActingAs("ADMINISTRATIVO").withdraw(TARGET_ID);

        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    @Test
    void withdrawingAStaffMemberWhoIsNotAPreceptorPublishesNoEvent() {
        target(StatusType.ACTIVE, "DOCENTE");

        serviceActingAs("ADMINISTRATIVO").withdraw(TARGET_ID);

        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    @Test
    void withdrawingAnAlreadyInactivePreceptorDoesNotPublishTheEventAgain() {
        target(StatusType.INACTIVE, "PRECEPTOR");
        when(preceptorCoverageFinder.orphanedAssignmentsOf(TARGET_ID)).thenReturn(List.of(
                new OrphanedPreceptorAssignment(1L, TARGET_ID, PreceptorTargetKind.COURSE, 5L)));

        serviceActingAs("ADMINISTRATIVO").withdraw(TARGET_ID);

        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }
}
