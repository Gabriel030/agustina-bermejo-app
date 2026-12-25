package com.red_escuela.backend.feedback.specialist;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformFeedbackRetentionScheduler {

    private final PlatformFeedbackRetentionJob platformFeedbackRetentionJob;

    public PlatformFeedbackRetentionScheduler(PlatformFeedbackRetentionJob platformFeedbackRetentionJob) {
        this.platformFeedbackRetentionJob = platformFeedbackRetentionJob;
    }

    @Scheduled(cron = "0 10 4 * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "PlatformFeedbackRetentionJob", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void run() {
        platformFeedbackRetentionJob.purgeExpiredFeedback();
    }
}
