package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.academicstructure.events.PlanCorrectionConfirmedEvent;
import com.red_escuela.backend.academicstructure.events.PlanCorrectionConfirmedEvent.AffectedStudent;
import com.red_escuela.backend.academicstructure.events.PlanCorrectionConfirmedEvent.Effect;
import com.red_escuela.backend.enrollment.api.EnrollmentStudentFinder;
import com.red_escuela.backend.identity.api.PreceptorScopeFinder;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.notification.domain.ClosureNotification;
import com.red_escuela.backend.notification.domain.PersonRecipient;
import com.red_escuela.backend.notification.entity.NotificationType;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlanCorrectionNotificationListenerTest {

    private final ProcessedEffectGuard effectGuard = mock(ProcessedEffectGuard.class);
    private final EnrollmentStudentFinder enrollmentStudentFinder = mock(EnrollmentStudentFinder.class);
    private final PreceptorScopeFinder preceptorScopeFinder = mock(PreceptorScopeFinder.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final List<Object> published = new ArrayList<>();
    private final ApplicationEventPublisher eventPublisher = published::add;
    private final PlanCorrectionNotificationListener listener = new PlanCorrectionNotificationListener(effectGuard,
            eventPublisher, enrollmentStudentFinder, preceptorScopeFinder, entityManager);

    @BeforeEach
    void stubCollaborators() {
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(2)).run();
            return true;
        }).when(effectGuard).runEffectOnce(any(), any(), any());
        when(enrollmentStudentFinder.findStudentPersonIdByProgramEnrollmentId(anyLong()))
                .thenAnswer(invocation -> Optional.of(1000L + (Long) invocation.getArgument(0)));
        when(preceptorScopeFinder.responsiblePersonIdsOfCohort(anyLong())).thenReturn(Set.of(9L));
        when(entityManager.getReference(any(), any())).thenAnswer(invocation -> {
            Person person = new Person();
            person.setId((Long) invocation.getArgument(1));
            return person;
        });
    }

    private static PlanCorrectionConfirmedEvent eventWith(AffectedStudent... students) {
        return PlanCorrectionConfirmedEvent.confirmed(77L, "Plan 2025", "se quitó una correlativa", List.of(students));
    }

    private List<ClosureNotification> publishedOf(NotificationType type) {
        return published.stream()
                .map(ClosureNotification.class::cast)
                .filter(notification -> notification.type() == type)
                .toList();
    }

    private static Long personIdOf(ClosureNotification notification) {
        return ((PersonRecipient) notification.recipients().get(0)).person().getId();
    }

    @Test
    void everyAffectedStudentGetsOneNoticeWithTheTextOfHisEffect() {
        listener.notifyPlanCorrectionConfirmed(eventWith(
                new AffectedStudent(1L, 5L, Effect.CAN_NOW_ENROLL, "Álgebra II", null),
                new AffectedStudent(2L, 5L, Effect.NOW_FAILING, "Análisis I", "Álgebra I"),
                new AffectedStudent(3L, 5L, Effect.GRADUATION_BROKEN, null, null)));

        List<ClosureNotification> students = publishedOf(NotificationType.PLAN_CORRECTION_STUDENT);
        assertThat(students).extracting(PlanCorrectionNotificationListenerTest::personIdOf).containsExactly(1001L, 1002L, 1003L);
        assertThat(students.get(0).message()).contains("Plan 2025").contains("se quitó una correlativa")
                .contains("Ahora podés anotarte en Álgebra II").contains("Lo que ya aprobaste o cursaste no cambia");
        assertThat(students.get(1).message())
                .contains("Ahora, para anotarte en Análisis I, necesitás tener aprobada Álgebra I");
        assertThat(students.get(2).message()).contains("Tu egreso pendiente deja de cumplirse");
        assertThat(students).allSatisfy(notification -> {
            assertThat(notification.relatedEntityType()).isEqualTo("PlanStructureCorrection");
            assertThat(notification.relatedEntityId()).isEqualTo(77L);
        });
    }

    @Test
    void eachPreceptorGetsASingleNoticeWithTheCountsOfHisCohorts() {
        listener.notifyPlanCorrectionConfirmed(eventWith(
                new AffectedStudent(1L, 5L, Effect.CAN_NOW_ENROLL, "Álgebra II", null),
                new AffectedStudent(2L, 6L, Effect.CAN_NOW_ENROLL, "Álgebra II", null),
                new AffectedStudent(3L, 6L, Effect.NOW_FAILING, "Análisis I", "Álgebra I")));

        List<ClosureNotification> preceptors = publishedOf(NotificationType.PLAN_CORRECTION_PRECEPTOR);
        assertThat(preceptors).hasSize(1);
        assertThat(personIdOf(preceptors.get(0))).isEqualTo(9L);
        assertThat(preceptors.get(0).message()).contains("Afecta a 3 alumnos de tus cohortes")
                .contains("2 pueden anotarse a algo nuevo").contains("1 pasan a incumplir un requisito");
    }

    @Test
    void aStudentWithoutPersonIsSkippedWithoutFailingTheRest() {
        when(enrollmentStudentFinder.findStudentPersonIdByProgramEnrollmentId(1L)).thenReturn(Optional.empty());

        listener.notifyPlanCorrectionConfirmed(eventWith(
                new AffectedStudent(1L, 5L, Effect.CAN_NOW_ENROLL, "Álgebra II", null),
                new AffectedStudent(2L, 5L, Effect.CAN_NOW_ENROLL, "Álgebra II", null)));

        assertThat(publishedOf(NotificationType.PLAN_CORRECTION_STUDENT)).extracting(PlanCorrectionNotificationListenerTest::personIdOf)
                .containsExactly(1002L);
    }

}
