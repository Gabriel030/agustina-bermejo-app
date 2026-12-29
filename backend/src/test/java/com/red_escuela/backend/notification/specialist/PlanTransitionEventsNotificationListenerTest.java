package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.enrollment.events.PlanTransitionBatchSuggestedEvent;
import com.red_escuela.backend.notification.domain.BillingOperationNotification;
import com.red_escuela.backend.notification.domain.NotificationTopic;
import com.red_escuela.backend.notification.entity.NotificationType;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class PlanTransitionEventsNotificationListenerTest {

    private final ProcessedEffectGuard effectGuard = mock(ProcessedEffectGuard.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final PlanTransitionEventsNotificationListener listener =
            new PlanTransitionEventsNotificationListener(effectGuard, eventPublisher, mock(EntityManager.class));

    @BeforeEach
    void runGuardedEffects() {
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(2)).run();
            return true;
        }).when(effectGuard).runEffectOnce(any(), any(), any());
    }

    @Test
    void suggestedBatchNoticeReachesDirectorAndAdministrationWithTheStudentCount() {
        listener.notifyPlanTransitionBatchSuggested(
                PlanTransitionBatchSuggestedEvent.suggested(31L, "Plan 1010/22", "Plan 2020/25", 4));

        ArgumentCaptor<BillingOperationNotification> published = ArgumentCaptor.forClass(BillingOperationNotification.class);
        verify(eventPublisher).publishEvent(published.capture());
        BillingOperationNotification notification = published.getValue();
        assertThat(notification.type()).isEqualTo(NotificationType.PLAN_TRANSITION_BATCH_SUGGESTED);
        assertThat(notification.message()).contains("4 alumno(s) fuera de plazo").contains("Plan 1010/22")
                .contains("Plan 2020/25").contains("Nada se aplica");
        assertThat(notification.recipients()).containsExactly(NotificationTopic.PLAN_TRANSITION_SUPERVISION);
        assertThat(notification.relatedEntityType()).isEqualTo("PlanTransitionBatch");
        assertThat(notification.relatedEntityId()).isEqualTo(31L);
    }
}
