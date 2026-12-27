package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.HealthState;
import com.red_escuela.backend.platform.domain.InstanceHealthSnapshot;
import com.red_escuela.backend.platform.domain.InstituteEnvironment;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InstanceHealthMetricsTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 27, 12, 0, 0);

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final InstanceHealthMetrics metrics = new InstanceHealthMetrics(registry, Clock.fixed(Instant.parse("2026-12-27T12:00:00Z"), ZoneOffset.UTC));

    private double gauge(String name, String institute) {
        return registry.get(name).tag("institute", institute).tag("environment", "PROD").gauge().value();
    }

    @Test
    void publishesTheStateAndTheSecondsSinceTheLastReportPerInstance() {
        metrics.publish(List.of(
                new InstanceHealthSnapshot(1L, "Instituto Norte", InstituteEnvironment.PROD, HealthState.CRITICAL, NOW.minusSeconds(90)),
                new InstanceHealthSnapshot(2L, "Instituto Sur", InstituteEnvironment.PROD, HealthState.OFFLINE, NOW.minusMinutes(20))));

        assertThat(gauge("platform.instance.health.state", "Instituto Norte")).isEqualTo(2.0);
        assertThat(gauge("platform.instance.health.state", "Instituto Sur")).isEqualTo(3.0);
        assertThat(gauge("platform.instance.seconds.since.report", "Instituto Norte")).isEqualTo(90.0);
        assertThat(gauge("platform.instance.seconds.since.report", "Instituto Sur")).isEqualTo(1200.0);
    }

    @Test
    void neverReportedInstanceHasStateMinusOneAndNoSecondsSinceReport() {
        metrics.publish(List.of(new InstanceHealthSnapshot(1L, "Instituto Norte", InstituteEnvironment.PROD, HealthState.NEVER, null)));

        assertThat(gauge("platform.instance.health.state", "Instituto Norte")).isEqualTo(-1.0);
        assertThat(registry.find("platform.instance.seconds.since.report").gauges()).isEmpty();
    }

    @Test
    void republishingDropsTheInstancesThatNoLongerExist() {
        metrics.publish(List.of(new InstanceHealthSnapshot(1L, "Instituto Norte", InstituteEnvironment.PROD, HealthState.OK, NOW)));

        metrics.publish(List.of());

        assertThat(registry.find("platform.instance.health.state").gauges()).isEmpty();
    }
}
