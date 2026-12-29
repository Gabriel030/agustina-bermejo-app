package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.payment.repository.MpWebhookReceivedEventRepository;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.retention.RetentionBatchPurger;
import com.red_escuela.backend.shared.retention.RetentionSettings;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class MpWebhookEventRetentionJob {

    private final RetentionBatchPurger purger;
    private final RetentionSettings settings;
    private final Clock clock;
    private final int retentionMonths;

    public MpWebhookEventRetentionJob(RetentionBatchPurger purger, RetentionSettings settings, Clock clock,
                                      MpWebhookReceivedEventRepository eventRepository, MeterRegistry meterRegistry,
                                      @Value("${app.retention.mp-webhook-event-months:24}") int retentionMonths) {
        if (retentionMonths < 1) {
            throw new IllegalArgumentException("app.retention.mp-webhook-event-months debe ser mayor o igual a 1");
        }
        this.purger = purger;
        this.settings = settings;
        this.clock = clock;
        this.retentionMonths = retentionMonths;
        Gauge.builder("billing.mp.webhook.events.rows", eventRepository, MpWebhookReceivedEventRepository::count)
                .register(meterRegistry);
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @Scheduled(cron = "0 50 3 * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "MpWebhookEventRetentionJob", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void run() {
        deleteExpiredEvents();
    }

    public int deleteExpiredEvents() {
        if (!settings.enabled()) {
            return 0;
        }
        LocalDateTime cutoff = LocalDateTime.now(clock).minusMonths(retentionMonths);
        return purger.purge("mp_webhook_received_event", "mp_webhook_received_event", "id",
                "processing_status = 'PROCESSED' and received_at < :cutoff", new MapSqlParameterSource("cutoff", cutoff));
    }
}
