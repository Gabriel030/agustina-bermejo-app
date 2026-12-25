package com.red_escuela.backend.feedback.specialist;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class FeedbackDataRetentionScheduler {

    private final FeedbackDataRetentionJob feedbackDataRetentionJob;

    public FeedbackDataRetentionScheduler(FeedbackDataRetentionJob feedbackDataRetentionJob) {
        this.feedbackDataRetentionJob = feedbackDataRetentionJob;
    }

    @Scheduled(cron = "0 55 3 * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "FeedbackDataRetentionJob", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void run() {
        feedbackDataRetentionJob.purgeExpiredSubmissions();
    }
}
