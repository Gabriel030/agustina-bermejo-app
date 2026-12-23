package com.red_escuela.backend.billing.run.service;

import com.red_escuela.backend.billing.run.repository.MonthlyInvoiceRunItemRepository;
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
public class FailedInvoiceBacklogMetrics {

    static final String JOB = "FailedInvoiceRetryJob";

    private final MonthlyInvoiceRunItemRepository itemRepository;
    private final ScheduledJobBacklogMetrics backlogMetrics;
    private final Clock clock;

    public FailedInvoiceBacklogMetrics(MonthlyInvoiceRunItemRepository itemRepository, ScheduledJobBacklogMetrics backlogMetrics, Clock clock) {
        this.itemRepository = itemRepository;
        this.backlogMetrics = backlogMetrics;
        this.clock = clock;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @EventListener(ApplicationReadyEvent.class)
    public void registerGauge() {
        backlogMetrics.register(JOB, this::oldestOverdueRetryAge);
    }

    Optional<Duration> oldestOverdueRetryAge() {
        LocalDateTime now = LocalDateTime.now(clock);
        Optional<LocalDateTime> oldestDueAt = itemRepository.findOldestDueFailedRetryAt(now);
        return oldestDueAt.map(dueAt -> Duration.between(dueAt, now));
    }
}
