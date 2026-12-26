package com.red_escuela.backend.feedback.specialist;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;

@Component
public record FeedbackRetentionSettings(boolean enabled, int instituteDays, int centralMonths) {

    public FeedbackRetentionSettings(
            @Value("${app.feedback.retention.enabled:true}") boolean enabled,
            @Value("${app.feedback.retention.institute-days:30}") int instituteDays,
            @Value("${app.feedback.retention.central-months:12}") int centralMonths) {
        this.enabled = enabled;
        this.instituteDays = requirePositive("institute-days", instituteDays);
        this.centralMonths = requirePositive("central-months", centralMonths);
    }

    public Instant instituteCutoff(Instant now) {
        return now.atZone(ZoneOffset.UTC).minusDays(instituteDays).toInstant();
    }

    public Instant centralCutoff(Instant now) {
        return now.atZone(ZoneOffset.UTC).minusMonths(centralMonths).toInstant();
    }

    private static int requirePositive(String property, int value) {
        if (value < 1) {
            throw new IllegalArgumentException("app.feedback.retention." + property + " debe ser mayor o igual a 1");
        }
        return value;
    }
}
