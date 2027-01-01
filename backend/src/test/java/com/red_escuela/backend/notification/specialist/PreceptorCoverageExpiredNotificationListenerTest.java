package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.identity.events.PreceptorCoverageExpiredEvent;
import com.red_escuela.backend.notification.domain.ActivePermissionRecipient;
import com.red_escuela.backend.notification.domain.ClosureNotification;
import com.red_escuela.backend.notification.entity.NotificationType;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class PreceptorCoverageExpiredNotificationListenerTest {

    private final ProcessedEffectGuard effectGuard = mock(ProcessedEffectGuard.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final PreceptorCoverageExpiredNotificationListener listener =
            new PreceptorCoverageExpiredNotificationListener(effectGuard, eventPublisher);

    private PreceptorCoverageExpiredEvent eventWith(int targets) {
        return PreceptorCoverageExpiredEvent.of(5L, 9L, "Marta Gomez", "Lucia Perez", LocalDate.of(2027, 5, 20), targets);
    }

    @Test
    void notifiesDirectorsAndAdministrativesWithBothNamesAndTheEndDate() {
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(2)).run();
            return true;
        }).when(effectGuard).runEffectOnce(any(), any(), any());

        listener.notifyPreceptorCoverageExpired(eventWith(3));

        ArgumentCaptor<ClosureNotification> published = ArgumentCaptor.forClass(ClosureNotification.class);
        verify(eventPublisher).publishEvent(published.capture());
        ClosureNotification notification = published.getValue();
        assertThat(notification.type()).isEqualTo(NotificationType.PRECEPTOR_COVERAGE_EXPIRED);
        assertThat(notification.message()).contains("Marta Gomez").contains("Lucia Perez").contains("3 comisiones o cohortes").contains("2027-05-20");
        assertThat(notification.recipients()).containsExactly(new ActivePermissionRecipient("notice.preceptor_coverage_expired"));
        assertThat(notification.relatedEntityId()).isEqualTo(9L);
    }

    @Test
    void retryingTheSameEventDoesNotPublishAnotherNotification() {
        PreceptorCoverageExpiredEvent event = eventWith(1);

        listener.notifyPreceptorCoverageExpired(event);

        verify(effectGuard).runEffectOnce(eq(event), eq(PreceptorCoverageExpiredNotificationListener.NOTIFY_PRECEPTOR_COVERAGE_EXPIRED_HANDLER), any());
        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }
}
