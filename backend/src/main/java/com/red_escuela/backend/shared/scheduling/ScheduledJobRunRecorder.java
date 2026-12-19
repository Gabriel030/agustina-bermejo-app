package com.red_escuela.backend.shared.scheduling;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class ScheduledJobRunRecorder {

    public static final String LAST_SUCCESS_METER = "scheduled.job.last.success.epoch.seconds";
    public static final String DURATION_METER = "scheduled.job.duration";
    public static final String EXPECTED_INTERVAL_METER = "scheduled.job.expected.interval.seconds";

    private final MeterRegistry meterRegistry;
    private final Clock clock;
    private final Map<String, AtomicLong> lastSuccess = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> expectedInterval = new ConcurrentHashMap<>();

    public ScheduledJobRunRecorder(MeterRegistry meterRegistry, Clock clock) {
        this.meterRegistry = meterRegistry;
        this.clock = clock;
    }

    public void registerJob(String job, Duration expected) {
        lastSuccess.computeIfAbsent(job, this::newLastSuccessGauge).compareAndSet(0L, clock.instant().getEpochSecond());
        if (expected != null) {
            expectedInterval.computeIfAbsent(job, name -> meterRegistry.gauge(EXPECTED_INTERVAL_METER, Tags.of("job", name), new AtomicLong()))
                    .accumulateAndGet(expected.toSeconds(), (current, candidate) -> current == 0L ? candidate : Math.min(current, candidate));
        }
    }

    public void recordSuccess(String job, Duration elapsed) {
        lastSuccess.computeIfAbsent(job, this::newLastSuccessGauge).set(clock.instant().getEpochSecond());
        meterRegistry.timer(DURATION_METER, "job", job, "outcome", "success").record(elapsed);
    }

    public void recordFailure(String job, Duration elapsed) {
        meterRegistry.timer(DURATION_METER, "job", job, "outcome", "failure").record(elapsed);
    }

    private AtomicLong newLastSuccessGauge(String job) {
        return meterRegistry.gauge(LAST_SUCCESS_METER, Tags.of("job", job), new AtomicLong());
    }
}
