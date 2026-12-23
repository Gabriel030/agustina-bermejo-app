package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.AdminCommandOutcome;
import com.red_escuela.backend.platform.domain.BrandingCommandOutcome;
import com.red_escuela.backend.platform.domain.DesiredAdminCommand;
import com.red_escuela.backend.platform.domain.DesiredBrandingCommand;
import com.red_escuela.backend.platform.domain.DesiredFeatureChange;
import com.red_escuela.backend.platform.domain.FeatureChangeOutcome;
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
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class PanelSynchronizer {

    private static final Logger log = LoggerFactory.getLogger(PanelSynchronizer.class);

    private final PanelHeartbeatClient heartbeatClient;
    private final PanelHeartbeatReportBuilder reportBuilder;
    private final PanelFeatureChangeApplier changeApplier;
    private final PanelAdminCommandApplier adminCommandApplier;
    private final PanelBrandingApplier brandingApplier;
    private final PanelSyncSchedule schedule;
    private final Clock clock;
    private final Map<Long, FeatureChangeOutcome> unreportedOutcomes = new ConcurrentHashMap<>();
    private final Map<Long, AdminCommandOutcome> unreportedAdminOutcomes = new ConcurrentHashMap<>();
    private final Map<Long, BrandingCommandOutcome> unreportedBrandingOutcomes = new ConcurrentHashMap<>();

    public PanelSynchronizer(
            PanelHeartbeatClient heartbeatClient,
            PanelHeartbeatReportBuilder reportBuilder,
            PanelFeatureChangeApplier changeApplier,
            PanelAdminCommandApplier adminCommandApplier,
            PanelBrandingApplier brandingApplier,
            Clock clock,
            @Value("${app.platform.panel-client.poll-interval-seconds:300}") long pollIntervalSeconds) {
        this.heartbeatClient = heartbeatClient;
        this.reportBuilder = reportBuilder;
        this.changeApplier = changeApplier;
        this.adminCommandApplier = adminCommandApplier;
        this.brandingApplier = brandingApplier;
        this.clock = clock;
        this.schedule = new PanelSyncSchedule(Duration.ofSeconds(pollIntervalSeconds));
    }

    public void synchronizeIfDue() {
        Instant now = clock.instant();
        if (!schedule.isDue(now)) {
            return;
        }
        Optional<InstituteHeartbeatReply> reply = sendHeartbeat(now);
        reply.ifPresent(received -> {
            boolean changed = applyDesiredChanges(received.desired());
            boolean adminChanged = applyAdminCommands(received.adminCommands());
            boolean brandingChanged = applyBrandingCommands(received.brandingCommands());
            if (changed || adminChanged || brandingChanged) {
                schedule.expedite(now);
            }
        });
    }

    private Optional<InstituteHeartbeatReply> sendHeartbeat(Instant now) {
        List<FeatureChangeOutcome> reported = List.copyOf(unreportedOutcomes.values());
        List<AdminCommandOutcome> reportedAdmin = List.copyOf(unreportedAdminOutcomes.values());
        List<BrandingCommandOutcome> reportedBranding = List.copyOf(unreportedBrandingOutcomes.values());
        try {
            InstituteHeartbeatReply reply = heartbeatClient.send(reportBuilder.build(reported, reportedAdmin, reportedBranding));
            reported.forEach(outcome -> unreportedOutcomes.remove(outcome.changeId(), outcome));
            reportedAdmin.forEach(outcome -> unreportedAdminOutcomes.remove(outcome.commandId(), outcome));
            reportedBranding.forEach(outcome -> unreportedBrandingOutcomes.remove(outcome.commandId(), outcome));
            schedule.recordSuccess(now, Duration.ofSeconds(reply.pollIntervalSeconds()));
            return Optional.of(reply);
        } catch (RuntimeException failure) {
            schedule.recordFailure(now);
            log.warn("No se pudo informar al panel central (fallos seguidos: {}): {}", schedule.consecutiveFailures(), failure.getMessage());
            return Optional.empty();
        }
    }

    private boolean applyDesiredChanges(List<DesiredFeatureChange> desiredChanges) {
        boolean anyOutcome = false;
        for (DesiredFeatureChange desired : desiredChanges) {
            try {
                FeatureChangeOutcome outcome = changeApplier.apply(desired);
                unreportedOutcomes.put(outcome.changeId(), outcome);
                anyOutcome = true;
            } catch (RuntimeException failure) {
                log.error("No se pudo aplicar el cambio {} pedido por el panel central: {}", desired.changeId(), failure.getMessage());
            }
        }
        return anyOutcome;
    }

    private boolean applyAdminCommands(List<DesiredAdminCommand> commands) {
        boolean anyOutcome = false;
        for (DesiredAdminCommand command : commands) {
            try {
                AdminCommandOutcome outcome = adminCommandApplier.apply(command);
                unreportedAdminOutcomes.put(outcome.commandId(), outcome);
                anyOutcome = true;
            } catch (RuntimeException failure) {
                log.error("No se pudo aplicar el pedido de ADMIN {} del panel central: {}", command.commandId(), failure.getMessage());
            }
        }
        return anyOutcome;
    }

    private boolean applyBrandingCommands(List<DesiredBrandingCommand> commands) {
        boolean anyOutcome = false;
        for (DesiredBrandingCommand command : commands) {
            try {
                BrandingCommandOutcome outcome = brandingApplier.apply(command);
                unreportedBrandingOutcomes.put(outcome.commandId(), outcome);
                anyOutcome = true;
            } catch (RuntimeException failure) {
                log.error("No se pudo aplicar el pedido de logo {} del panel central: {}", command.commandId(), failure.getMessage());
            }
        }
        return anyOutcome;
    }
}
