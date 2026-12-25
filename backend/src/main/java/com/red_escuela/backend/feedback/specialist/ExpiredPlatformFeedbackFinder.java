package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.repository.PlatformFeedbackRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class ExpiredPlatformFeedbackFinder {

    private final PlatformFeedbackRepository platformFeedbackRepository;

    public ExpiredPlatformFeedbackFinder(PlatformFeedbackRepository platformFeedbackRepository) {
        this.platformFeedbackRepository = platformFeedbackRepository;
    }

    public List<UUID> findIdsToPurge(Instant cutoff, int limit) {
        return platformFeedbackRepository.findIdsToPurgeUpTo(cutoff, PageRequest.ofSize(limit));
    }
}
