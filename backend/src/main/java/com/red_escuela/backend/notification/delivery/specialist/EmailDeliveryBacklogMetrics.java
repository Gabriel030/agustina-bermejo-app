package com.red_escuela.backend.notification.delivery.specialist;

import com.red_escuela.backend.notification.delivery.domain.DeliveryCategory;
import com.red_escuela.backend.notification.delivery.domain.DeliveryChannel;
import com.red_escuela.backend.notification.delivery.domain.DeliveryStatus;
import com.red_escuela.backend.notification.delivery.repository.NotificationDeliveryRepository;
import com.red_escuela.backend.shared.scheduling.ScheduledJobBacklogMetrics;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class EmailDeliveryBacklogMetrics {

    static final String JOB = "EmailDeliveryDispatchJob";
    private static final List<DeliveryStatus> WAITING = List.of(DeliveryStatus.QUEUED, DeliveryStatus.DEFERRED);

    private final NotificationDeliveryRepository deliveryRepository;
    private final ScheduledJobBacklogMetrics backlogMetrics;
    private final Clock clock;

    public EmailDeliveryBacklogMetrics(NotificationDeliveryRepository deliveryRepository, ScheduledJobBacklogMetrics backlogMetrics, Clock clock) {
        this.deliveryRepository = deliveryRepository;
        this.backlogMetrics = backlogMetrics;
        this.clock = clock;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void registerGauge() {
        backlogMetrics.register(JOB, this::oldestDueDeliveryAge);
    }

    Optional<Duration> oldestDueDeliveryAge() {
        LocalDateTime now = LocalDateTime.now(clock);
        Optional<LocalDate> oldestScheduledFor = deliveryRepository.findOldestDueScheduledFor(
                DeliveryChannel.EMAIL, DeliveryCategory.COLLECTION_REMINDER, WAITING, now.toLocalDate(), clock.instant());
        return oldestScheduledFor.map(scheduledFor -> Duration.between(scheduledFor.atStartOfDay(), now));
    }
}
