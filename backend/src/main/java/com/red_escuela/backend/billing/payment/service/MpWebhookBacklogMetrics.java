package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.payment.domain.MpWebhookProcessingStatus;
import com.red_escuela.backend.billing.payment.repository.MpWebhookReceivedEventRepository;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.scheduling.ScheduledJobBacklogMetrics;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

@Component
public class MpWebhookBacklogMetrics {

    static final String JOB = "MpWebhookReceivedEventReprocessingJob";

    private final MpWebhookReceivedEventRepository receivedEventRepository;
    private final ScheduledJobBacklogMetrics backlogMetrics;
    private final Clock clock;

    public MpWebhookBacklogMetrics(MpWebhookReceivedEventRepository receivedEventRepository, ScheduledJobBacklogMetrics backlogMetrics, Clock clock) {
        this.receivedEventRepository = receivedEventRepository;
        this.backlogMetrics = backlogMetrics;
        this.clock = clock;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @EventListener(ApplicationReadyEvent.class)
    public void registerGauge() {
        backlogMetrics.register(JOB, this::oldestUnprocessedAge);
    }

    Optional<Duration> oldestUnprocessedAge() {
        LocalDateTime now = LocalDateTime.now(clock);
        Optional<LocalDateTime> oldestReceivedAt = receivedEventRepository.findOldestReceivedAt(MpWebhookProcessingStatus.RECEIVED);
        return oldestReceivedAt.map(receivedAt -> Duration.between(receivedAt, now));
    }
}
