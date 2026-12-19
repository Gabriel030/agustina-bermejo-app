package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.enrollment.events.InformativeSessionCancelledEvent;
import com.red_escuela.backend.enrollment.events.InformativeSessionChangedEvent;
import com.red_escuela.backend.notification.domain.DomainNotificationEvent;
import com.red_escuela.backend.notification.entity.NotificationType;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InformativeSessionNotificationListenerTest {

    private final ProcessedEffectGuard effectGuard = mock(ProcessedEffectGuard.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final InformativeSessionNotificationListener listener =
            new InformativeSessionNotificationListener(effectGuard, eventPublisher, entityManager);
    private final LocalDateTime scheduledAt = LocalDateTime.of(2045, 6, 12, 20, 5);

    @BeforeEach
    void runGuardedEffects() {
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(2)).run();
            return true;
        }).when(effectGuard).runEffectOnce(any(), any(), any());
        when(entityManager.getReference(any(), any())).thenAnswer(invocation -> new com.red_escuela.backend.identity.entity.Person());
    }

    private DomainNotificationEvent publishedNotification() {
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(captor.capture());
        return (DomainNotificationEvent) captor.getValue();
    }

    @Test
    void cancellationReachesEveryRegisteredPersonWithTheDateInSpanish() {
        listener.notifyRegisteredOfCancellation(InformativeSessionCancelledEvent.cancelled(5L, "Charla de ingreso", scheduledAt, null, List.of(1L, 2L)));

        DomainNotificationEvent notification = publishedNotification();
        assertThat(notification.type()).isEqualTo(NotificationType.INFORMATIVE_SESSION_CANCELLED);
        assertThat(notification.recipients()).hasSize(2);
        assertThat(notification.relatedEntityId()).isEqualTo(5L);
        assertThat(notification.message()).isEqualTo("Se canceló la reunión informativa \"Charla de ingreso\" del 12/06/2045 a las 20:05.");
    }

    @Test
    void cancellationMessageIncludesTheReasonWhenThereIsOne() {
        listener.notifyRegisteredOfCancellation(InformativeSessionCancelledEvent.cancelled(5L, "Charla de ingreso", scheduledAt,
                "Se suspende por feriado", List.of(1L)));

        assertThat(publishedNotification().message()).isEqualTo(
                "Se canceló la reunión informativa \"Charla de ingreso\" del 12/06/2045 a las 20:05. Motivo: Se suspende por feriado");
    }

    @Test
    void changeCarriesTheNewDate() {
        listener.notifyRegisteredOfChange(InformativeSessionChangedEvent.changed(5L, "Charla de ingreso", scheduledAt, List.of(1L)));

        DomainNotificationEvent notification = publishedNotification();
        assertThat(notification.type()).isEqualTo(NotificationType.INFORMATIVE_SESSION_CHANGED);
        assertThat(notification.recipients()).hasSize(1);
        assertThat(notification.message()).contains("Ahora es el 12/06/2045 a las 20:05");
    }

    @Test
    void sessionsWithoutRegistrationsNotifyNobody() {
        listener.notifyRegisteredOfCancellation(InformativeSessionCancelledEvent.cancelled(5L, "Charla", scheduledAt, null, List.of()));
        listener.notifyRegisteredOfChange(InformativeSessionChangedEvent.changed(5L, "Charla", scheduledAt, List.of()));

        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    @Test
    void rejectionMessageIncludesTheReasonOnlyWhenThereIsOne() {
        assertThat(ProgramApplicationApprovedNotificationListener.rejectionMessageOf("Diseño", "Falta documentación"))
                .isEqualTo("No pudimos aprobar tu solicitud para Diseño. Motivo: Falta documentación");
        assertThat(ProgramApplicationApprovedNotificationListener.rejectionMessageOf("Diseño", " ")).isEqualTo("No pudimos aprobar tu solicitud para Diseño.");
        assertThat(ProgramApplicationApprovedNotificationListener.rejectionMessageOf("Diseño", null)).isEqualTo("No pudimos aprobar tu solicitud para Diseño.");
    }
}
