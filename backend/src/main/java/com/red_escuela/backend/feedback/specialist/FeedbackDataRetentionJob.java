package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.shared.retention.RetentionSettings;
import com.red_escuela.backend.shared.scheduling.ScheduledJobFailureCounter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class FeedbackDataRetentionJob {

    private static final Logger log = LoggerFactory.getLogger(FeedbackDataRetentionJob.class);
    private static final String JOB_NAME = "FeedbackDataRetentionJob";

    private final ExpiredFeedbackSubmissionFinder expiredFeedbackSubmissionFinder;
    private final FeedbackSubmissionPurger feedbackSubmissionPurger;
    private final FeedbackRetentionSettings feedbackRetentionSettings;
    private final RetentionSettings retentionSettings;
    private final ScheduledJobFailureCounter failureCounter;
    private final Clock clock;

    public FeedbackDataRetentionJob(ExpiredFeedbackSubmissionFinder expiredFeedbackSubmissionFinder, FeedbackSubmissionPurger feedbackSubmissionPurger,
                                    FeedbackRetentionSettings feedbackRetentionSettings, RetentionSettings retentionSettings,
                                    ScheduledJobFailureCounter failureCounter, Clock clock) {
        this.expiredFeedbackSubmissionFinder = expiredFeedbackSubmissionFinder;
        this.feedbackSubmissionPurger = feedbackSubmissionPurger;
        this.feedbackRetentionSettings = feedbackRetentionSettings;
        this.retentionSettings = retentionSettings;
        this.failureCounter = failureCounter;
        this.clock = clock;
    }

    public int purgeExpiredSubmissions() {
        return purgeExpiredSubmissions(clock.instant());
    }

    public int purgeExpiredSubmissions(Instant now) {
        if (!retentionSettings.enabled() || !feedbackRetentionSettings.enabled()) {
            return 0;
        }
        Instant cutoff = feedbackRetentionSettings.instituteCutoff(now);
        int batchSize = retentionSettings.batchSize();
        int purged = 0;
        for (int round = 0; round < retentionSettings.maxBatchesPerRun(); round++) {
            List<UUID> batch = expiredFeedbackSubmissionFinder.findIdsToPurge(cutoff, batchSize);
            int purgedInRound = purgeBatch(batch, now);
            purged += purgedInRound;
            if (batch.size() < batchSize || purgedInRound == 0) {
                break;
            }
        }
        log.info("Retención de feedback del instituto: {} envíos purgados", purged);
        return purged;
    }

    private int purgeBatch(List<UUID> submissionIds, Instant now) {
        int purged = 0;
        for (UUID submissionId : submissionIds) {
            if (purgeSafely(submissionId, now)) {
                purged++;
            }
        }
        return purged;
    }

    private boolean purgeSafely(UUID submissionId, Instant now) {
        try {
            return feedbackSubmissionPurger.purgeSubmission(submissionId, now);
        } catch (RuntimeException failure) {
            log.warn("No se pudo purgar el envío de feedback {}: {}", submissionId, failure.getMessage());
            failureCounter.record(JOB_NAME, failure);
            return false;
        }
    }
}
