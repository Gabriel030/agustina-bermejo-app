package com.red_escuela.backend.platform.infrastructure;

import com.red_escuela.backend.platform.domain.CumulativeCounters;
import com.red_escuela.backend.platform.domain.ScheduledJobReading;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class InstanceMeterReader {

    private static final double OPEN_CIRCUIT_STATE = 1.0;
    private static final double PERCENT = 100.0;

    private final MeterRegistry meterRegistry;

    public InstanceMeterReader(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public Optional<Long> readHeapUsedBytes() {
        return sumOfHeapGauges("jvm.memory.used");
    }

    public Optional<Long> readHeapMaxBytes() {
        return sumOfHeapGauges("jvm.memory.max");
    }

    public Optional<Double> readProcessCpuPercent() {
        return gaugeValue("process.cpu.usage")
                .filter(usage -> usage >= 0)
                .map(usage -> Math.round(Math.min(PERCENT, usage * PERCENT) * 100.0) / 100.0);
    }

    public Optional<Long> readProcessUptimeSeconds() {
        return gaugeValue("process.uptime").map(Double::longValue);
    }

    public Optional<Integer> readPoolActive() {
        return gaugeValue("hikaricp.connections.active").map(Double::intValue);
    }

    public Optional<Integer> readPoolMax() {
        return gaugeValue("hikaricp.connections.max").map(Double::intValue);
    }

    public Optional<Integer> readPoolPending() {
        return gaugeValue("hikaricp.connections.pending").map(Double::intValue);
    }

    public Optional<Long> readOutboxOldestSeconds() {
        return gaugeValue("modulith.events.oldest.incomplete.seconds").map(Double::longValue);
    }

    public Optional<Integer> readDeadLetters() {
        return gaugeValue("modulith.events.dead.letter").map(Double::intValue);
    }

    public Optional<Integer> readOpenCircuits() {
        Collection<Gauge> gauges = meterRegistry.find("resilience.circuitbreaker.state").gauges();
        if (gauges.isEmpty()) {
            return Optional.empty();
        }
        long open = gauges.stream().filter(gauge -> gauge.value() == OPEN_CIRCUIT_STATE).count();
        return Optional.of((int) open);
    }

    public List<ScheduledJobReading> readScheduledJobs() {
        Map<String, Long> expected = new HashMap<>();
        meterRegistry.find("scheduled.job.expected.interval.seconds").gauges().stream()
                .filter(gauge -> gauge.getId().getTag("job") != null)
                .forEach(gauge -> expected.put(gauge.getId().getTag("job"), (long) gauge.value()));
        return meterRegistry.find("scheduled.job.last.success.epoch.seconds").gauges().stream()
                .filter(gauge -> gauge.getId().getTag("job") != null)
                .map(gauge -> new ScheduledJobReading(gauge.getId().getTag("job"), (long) gauge.value(), expected.get(gauge.getId().getTag("job"))))
                .toList();
    }

    public CumulativeCounters<String> readScheduledJobFailureCounters() {
        Map<String, Long> failures = new HashMap<>();
        for (Counter counter : meterRegistry.find("scheduled.job.failures").counters()) {
            String job = counter.getId().getTag("job");
            if (job != null) {
                failures.merge(job, (long) counter.count(), Long::sum);
            }
        }
        return new CumulativeCounters<>(failures);
    }

    private Optional<Double> gaugeValue(String name) {
        Gauge gauge = meterRegistry.find(name).gauge();
        if (gauge == null) {
            return Optional.empty();
        }
        double value = gauge.value();
        return Double.isNaN(value) ? Optional.empty() : Optional.of(value);
    }

    private Optional<Long> sumOfHeapGauges(String name) {
        Collection<Gauge> gauges = meterRegistry.find(name).tag("area", "heap").gauges();
        if (gauges.isEmpty()) {
            return Optional.empty();
        }
        long sum = gauges.stream().mapToDouble(Gauge::value).filter(value -> value >= 0).mapToLong(value -> (long) value).sum();
        return Optional.of(sum);
    }
}
