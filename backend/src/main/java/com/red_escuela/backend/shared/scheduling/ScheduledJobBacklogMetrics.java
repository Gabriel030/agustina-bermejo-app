package com.red_escuela.backend.shared.scheduling;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;
import java.util.function.Supplier;

@Component
public class ScheduledJobBacklogMetrics {

    public static final String METER_NAME = "scheduled.job.backlog.seconds";

    private final MeterRegistry meterRegistry;

    public ScheduledJobBacklogMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void register(String job, Supplier<Optional<Duration>> oldestPendingAge) {
        Supplier<Number> seconds = () -> secondsOf(oldestPendingAge);
        Gauge.builder(METER_NAME, seconds)
                .tag("job", job)
                .baseUnit("seconds")
                .register(meterRegistry);
    }

    private double secondsOf(Supplier<Optional<Duration>> oldestPendingAge) {
        try {
            Optional<Duration> age = oldestPendingAge.get();
            long seconds = age.map(Duration::toSeconds).orElse(0L);
            return Math.max(seconds, 0L);
        } catch (RuntimeException failure) {
            return Double.NaN;
        }
    }
}
