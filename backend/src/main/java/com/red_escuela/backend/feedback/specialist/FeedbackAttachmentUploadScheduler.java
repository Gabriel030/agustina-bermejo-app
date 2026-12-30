package com.red_escuela.backend.feedback.specialist;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class FeedbackAttachmentUploadScheduler {

    private final FeedbackAttachmentUploadJob feedbackAttachmentUploadJob;

    public FeedbackAttachmentUploadScheduler(FeedbackAttachmentUploadJob feedbackAttachmentUploadJob) {
        this.feedbackAttachmentUploadJob = feedbackAttachmentUploadJob;
    }

    @Scheduled(fixedDelayString = "${app.feedback.upload-tick:PT60S}", initialDelayString = "${app.platform.panel-client.initial-delay:PT60S}", zone = "${app.timezone}")
    @SchedulerLock(name = "FeedbackAttachmentUploadJob", lockAtMostFor = "PT10M", lockAtLeastFor = "PT5S")
    public void run() {
        feedbackAttachmentUploadJob.uploadDueAttachments();
    }
}
