package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.InstanceHealthSnapshot;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.MultiGauge;
import io.micrometer.core.instrument.Tags;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class InstanceHealthMetrics {

    static final String STATE_METER_NAME = "platform.instance.health.state";
    static final String SECONDS_SINCE_REPORT_METER_NAME = "platform.instance.seconds.since.report";

    private final MultiGauge stateGauge;
    private final MultiGauge secondsSinceReportGauge;
    private final Clock clock;

    public InstanceHealthMetrics(MeterRegistry meterRegistry, Clock clock) {
        this.stateGauge = MultiGauge.builder(STATE_METER_NAME).register(meterRegistry);
        this.secondsSinceReportGauge = MultiGauge.builder(SECONDS_SINCE_REPORT_METER_NAME).register(meterRegistry);
        this.clock = clock;
    }

    public void publish(List<InstanceHealthSnapshot> snapshots) {
        LocalDateTime now = LocalDateTime.now(clock);
        stateGauge.register(snapshots.stream().map(this::stateRow).toList(), true);
        secondsSinceReportGauge.register(snapshots.stream()
                .filter(snapshot -> snapshot.lastSeenAt() != null)
                .map(snapshot -> secondsSinceReportRow(snapshot, now))
                .toList(), true);
    }

    private MultiGauge.Row<Number> stateRow(InstanceHealthSnapshot snapshot) {
        return MultiGauge.Row.of(tagsOf(snapshot), snapshot.state().gaugeValue());
    }

    private MultiGauge.Row<Number> secondsSinceReportRow(InstanceHealthSnapshot snapshot, LocalDateTime now) {
        long seconds = Math.max(Duration.between(snapshot.lastSeenAt(), now).toSeconds(), 0L);
        return MultiGauge.Row.of(tagsOf(snapshot), seconds);
    }

    private static Tags tagsOf(InstanceHealthSnapshot snapshot) {
        return Tags.of("institute", snapshot.instituteName(), "environment", snapshot.environment().name());
    }
}
