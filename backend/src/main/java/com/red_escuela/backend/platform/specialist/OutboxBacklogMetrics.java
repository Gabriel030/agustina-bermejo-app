package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.repository.PlatformOutboundMessageRepository;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.function.Supplier;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class OutboxBacklogMetrics {

    static final String METER_NAME = "platform.outbox.backlog";

    private final PlatformOutboundMessageRepository outboundMessageRepository;
    private final MeterRegistry meterRegistry;
    private final Clock clock;

    public OutboxBacklogMetrics(PlatformOutboundMessageRepository outboundMessageRepository, MeterRegistry meterRegistry, Clock clock) {
        this.outboundMessageRepository = outboundMessageRepository;
        this.meterRegistry = meterRegistry;
        this.clock = clock;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void registerGauges() {
        register(Measure.PENDING_MESSAGES, this::pendingMessages);
        register(Measure.OLDEST_PENDING_SECONDS, this::oldestPendingSeconds);
    }

    double pendingMessages() {
        return outboundMessageRepository.countPending();
    }

    double oldestPendingSeconds() {
        LocalDateTime now = LocalDateTime.now(clock);
        return outboundMessageRepository.findOldestPendingCreatedAt()
                .map(oldest -> Duration.between(oldest, now).toSeconds())
                .map(seconds -> Math.max(seconds, 0L))
                .orElse(0L);
    }

    private void register(Measure measure, Supplier<Number> reading) {
        Gauge.builder(METER_NAME, () -> readSafely(reading))
                .tag("measure", measure.tagValue())
                .register(meterRegistry);
    }

    private double readSafely(Supplier<Number> reading) {
        try {
            return reading.get().doubleValue();
        } catch (RuntimeException failure) {
            return Double.NaN;
        }
    }

    enum Measure {
        PENDING_MESSAGES,
        OLDEST_PENDING_SECONDS;

        String tagValue() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
