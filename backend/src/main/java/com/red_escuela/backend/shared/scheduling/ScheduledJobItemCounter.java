package com.red_escuela.backend.shared.scheduling;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class ScheduledJobItemCounter {

    public static final String METER_NAME = "scheduled.job.items";

    private final MeterRegistry meterRegistry;

    public ScheduledJobItemCounter(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void success(String job) {
        meterRegistry.counter(METER_NAME, "job", job, "result", "success").increment();
    }

    public void failure(String job) {
        meterRegistry.counter(METER_NAME, "job", job, "result", "failure").increment();
    }
}
