package com.red_escuela.backend.shared.scheduling;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ScheduledJobBacklogMetricsTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final ScheduledJobBacklogMetrics backlogMetrics = new ScheduledJobBacklogMetrics(registry);

    private double backlogOf(String job) {
        return registry.get(ScheduledJobBacklogMetrics.METER_NAME).tag("job", job).gauge().value();
    }

    @Test
    void theGaugeReportsTheAgeOfTheOldestPendingItemInSeconds() {
        backlogMetrics.register("QueueJob", () -> Optional.of(Duration.ofMinutes(90)));

        assertThat(backlogOf("QueueJob")).isEqualTo(5400.0);
    }

    @Test
    void anEmptyQueueReportsZero() {
        backlogMetrics.register("QueueJob", Optional::empty);

        assertThat(backlogOf("QueueJob")).isZero();
    }

    @Test
    void anAgeInTheFutureReportsZero() {
        backlogMetrics.register("QueueJob", () -> Optional.of(Duration.ofSeconds(-30)));

        assertThat(backlogOf("QueueJob")).isZero();
    }

    @Test
    void aFailingQueryReportsNaNInsteadOfBreakingTheScrape() {
        backlogMetrics.register("QueueJob", () -> {
            throw new IllegalStateException("database down");
        });

        assertThat(backlogOf("QueueJob")).isNaN();
    }

    @Test
    void eachJobHasItsOwnSeries() {
        backlogMetrics.register("FirstJob", () -> Optional.of(Duration.ofSeconds(10)));
        backlogMetrics.register("SecondJob", () -> Optional.of(Duration.ofSeconds(20)));

        assertThat(backlogOf("FirstJob")).isEqualTo(10.0);
        assertThat(backlogOf("SecondJob")).isEqualTo(20.0);
    }
}
