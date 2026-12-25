package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.shared.retention.RetentionSettings;
import com.red_escuela.backend.shared.scheduling.ScheduledJobFailureCounter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformFeedbackRetentionJob {

    private static final Logger log = LoggerFactory.getLogger(PlatformFeedbackRetentionJob.class);
    private static final String JOB_NAME = "PlatformFeedbackRetentionJob";

    private final ExpiredPlatformFeedbackFinder expiredPlatformFeedbackFinder;
    private final PlatformFeedbackPurger platformFeedbackPurger;
    private final FeedbackRetentionSettings feedbackRetentionSettings;
    private final RetentionSettings retentionSettings;
    private final ScheduledJobFailureCounter failureCounter;
    private final Clock clock;

    public PlatformFeedbackRetentionJob(ExpiredPlatformFeedbackFinder expiredPlatformFeedbackFinder, PlatformFeedbackPurger platformFeedbackPurger,
                                        FeedbackRetentionSettings feedbackRetentionSettings, RetentionSettings retentionSettings,
                                        ScheduledJobFailureCounter failureCounter, Clock clock) {
        this.expiredPlatformFeedbackFinder = expiredPlatformFeedbackFinder;
        this.platformFeedbackPurger = platformFeedbackPurger;
        this.feedbackRetentionSettings = feedbackRetentionSettings;
        this.retentionSettings = retentionSettings;
        this.failureCounter = failureCounter;
        this.clock = clock;
    }

    public int purgeExpiredFeedback() {
        return purgeExpiredFeedback(clock.instant());
    }

    public int purgeExpiredFeedback(Instant now) {
        if (!retentionSettings.enabled() || !feedbackRetentionSettings.enabled()) {
            return 0;
        }
        Instant cutoff = feedbackRetentionSettings.centralCutoff(now);
        int batchSize = retentionSettings.batchSize();
        int purged = 0;
        for (int round = 0; round < retentionSettings.maxBatchesPerRun(); round++) {
            List<UUID> batch = expiredPlatformFeedbackFinder.findIdsToPurge(cutoff, batchSize);
            int purgedInRound = purgeBatch(batch);
            purged += purgedInRound;
            if (batch.size() < batchSize || purgedInRound == 0) {
                break;
            }
        }
        log.info("Retención de feedback de la central: {} entradas borradas", purged);
        return purged;
    }

    private int purgeBatch(List<UUID> feedbackIds) {
        int purged = 0;
        for (UUID feedbackId : feedbackIds) {
            if (purgeSafely(feedbackId)) {
                purged++;
            }
        }
        return purged;
    }

    private boolean purgeSafely(UUID feedbackId) {
        try {
            return platformFeedbackPurger.purgeFeedback(feedbackId);
        } catch (RuntimeException failure) {
            log.warn("No se pudo borrar la entrada de feedback {}: {}", feedbackId, failure.getMessage());
            failureCounter.record(JOB_NAME, failure);
            return false;
        }
    }
}
