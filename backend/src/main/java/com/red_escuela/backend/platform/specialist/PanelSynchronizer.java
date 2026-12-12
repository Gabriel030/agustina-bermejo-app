package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.InstituteHeartbeatReply;
import com.red_escuela.backend.platform.domain.PanelSyncSchedule;
import com.red_escuela.backend.platform.infrastructure.PanelHeartbeatClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class PanelSynchronizer {

    private static final Logger log = LoggerFactory.getLogger(PanelSynchronizer.class);

    private final PanelHeartbeatClient heartbeatClient;
    private final PanelHeartbeatReportBuilder reportBuilder;
    private final PanelSyncSchedule schedule;
    private final Clock clock;

    public PanelSynchronizer(
            PanelHeartbeatClient heartbeatClient,
            PanelHeartbeatReportBuilder reportBuilder,
            Clock clock,
            @Value("${app.platform.panel-client.poll-interval-seconds:300}") long pollIntervalSeconds) {
        this.heartbeatClient = heartbeatClient;
        this.reportBuilder = reportBuilder;
        this.clock = clock;
        this.schedule = new PanelSyncSchedule(Duration.ofSeconds(pollIntervalSeconds));
    }

    public void synchronizeIfDue() {
        Instant now = clock.instant();
        if (!schedule.isDue(now)) {
            return;
        }
        try {
            InstituteHeartbeatReply reply = heartbeatClient.send(reportBuilder.build());
            schedule.recordSuccess(now, Duration.ofSeconds(reply.pollIntervalSeconds()));
        } catch (RuntimeException failure) {
            schedule.recordFailure(now);
            log.warn("No se pudo informar al panel central (fallos seguidos: {}): {}", schedule.consecutiveFailures(), failure.getMessage());
        }
    }
}
