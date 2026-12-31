package com.red_escuela.backend.notification.delivery.specialist;

import com.red_escuela.backend.shared.scheduling.ScheduledJobFailureCounter;
import io.micrometer.core.instrument.MeterRegistry;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.mail.transactional", name = "delivery-status-tracking", havingValue = "true")
public class EmailDeliveryStatusScheduler {

    private static final Logger log = LoggerFactory.getLogger(EmailDeliveryStatusScheduler.class);

    private final EmailDeliveryStatusJob statusJob;
    private final ScheduledJobFailureCounter failureCounter;

    public EmailDeliveryStatusScheduler(EmailDeliveryStatusJob statusJob, MeterRegistry meterRegistry) {
        this.statusJob = statusJob;
        this.failureCounter = new ScheduledJobFailureCounter(meterRegistry);
    }

    @Scheduled(cron = "0 */5 * * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "EmailDeliveryStatusJob", lockAtMostFor = "PT30M", lockAtLeastFor = "PT30S")
    public void wakeUpStatusJob() {
        try {
            statusJob.updateDeliveryStatuses();
        } catch (RuntimeException failure) {
            failureCounter.record("EmailDeliveryStatusJob", failure);
            log.warn("Email delivery status update failed cause={}", failure.getClass().getSimpleName());
        }
    }
}
