package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.identity.events.OrphanedPreceptorAssignment;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import com.red_escuela.backend.identity.events.PreceptorWithdrawnEvent;
import com.red_escuela.backend.notification.domain.ActiveStaffRolesRecipient;
import com.red_escuela.backend.notification.domain.ClosureNotification;
import com.red_escuela.backend.notification.entity.NotificationType;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class PreceptorWithdrawnNotificationListenerTest {

    private final ProcessedEffectGuard effectGuard = mock(ProcessedEffectGuard.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final PreceptorWithdrawnNotificationListener listener =
            new PreceptorWithdrawnNotificationListener(effectGuard, eventPublisher);

    private PreceptorWithdrawnEvent eventWith(int assignments) {
        List<OrphanedPreceptorAssignment> orphaned = new java.util.ArrayList<>();
        for (int index = 0; index < assignments; index++) {
            orphaned.add(new OrphanedPreceptorAssignment((long) index, 9L, PreceptorTargetKind.COURSE_SECTION, 100L + index));
        }
        return PreceptorWithdrawnEvent.of(9L, "Marta Gomez", orphaned);
    }

    private void runGuardedEffects() {
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(2)).run();
            return true;
        }).when(effectGuard).runEffectOnce(any(), any(), any());
    }

    @Test
    void notifiesDirectorsAdministrativesAndSubdirectorsWithNameAndAssignmentCount() {
        runGuardedEffects();

        listener.notifyPreceptorWithdrawn(eventWith(3));

        ArgumentCaptor<ClosureNotification> published = ArgumentCaptor.forClass(ClosureNotification.class);
        verify(eventPublisher).publishEvent(published.capture());
        ClosureNotification notification = published.getValue();
        assertThat(notification.type()).isEqualTo(NotificationType.PRECEPTOR_WITHDRAWN);
        assertThat(notification.message()).contains("Marta Gomez").contains("3 asignaciones");
        assertThat(notification.recipients()).containsExactly(new ActiveStaffRolesRecipient("DIRECTOR", "ADMINISTRATIVO", "SUBDIRECTOR"));
        assertThat(notification.relatedEntityId()).isEqualTo(9L);
    }

    @Test
    void singleAssignmentIsWrittenInSingular() {
        runGuardedEffects();

        listener.notifyPreceptorWithdrawn(eventWith(1));

        ArgumentCaptor<ClosureNotification> published = ArgumentCaptor.forClass(ClosureNotification.class);
        verify(eventPublisher).publishEvent(published.capture());
        assertThat(published.getValue().message()).contains("1 asignación de preceptor");
    }

    @Test
    void retryingTheSameEventDoesNotPublishAnotherNotification() {
        PreceptorWithdrawnEvent event = eventWith(2);

        listener.notifyPreceptorWithdrawn(event);

        verify(effectGuard).runEffectOnce(eq(event), eq(PreceptorWithdrawnNotificationListener.NOTIFY_PRECEPTOR_WITHDRAWN_HANDLER), any());
        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }
}
