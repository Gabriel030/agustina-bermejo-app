package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.HealthBand;
import com.red_escuela.backend.platform.domain.HealthThresholds;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;

@Component
@ConfigurationProperties(prefix = "app.platform.health")
@Getter
@Setter
public class HealthSettings {

    private Duration offlineAfter = Duration.ofMinutes(15);
    private int staleFactor = 3;
    private Duration defaultInterval = Duration.ofSeconds(60);
    private Band serverErrorsPercent = new Band(1, 5);
    private Band latencyP95Ms = new Band(1000, 2000);
    private BigDecimal clientErrorsWarningPercent = BigDecimal.valueOf(25);
    private BigDecimal clientErrorsMinRequestsPerSecond = new BigDecimal("0.1");
    private Band hostCpuPercent = new Band(80, 95);
    private Band memoryAvailablePercent = new Band(15, 7);
    private Band diskFreePercent = new Band(25, 15);
    private Band heapPercent = new Band(85, 95);
    private Band poolPercent = new Band(80, 90);
    private Band dbConnectionsPercent = new Band(80, 95);
    private Band longestQueryMs = new Band(30000, 60000);
    private Duration backupMaxAge = Duration.ofHours(13);
    private Band outboxOldestSeconds = new Band(900, 3600);
    private Band restartsPerHour = new Band(2, 4);
    private Duration shortSustain = Duration.ofMinutes(5);
    private Duration longSustain = Duration.ofMinutes(10);
    private Duration circuitOpenFor = Duration.ofMinutes(15);
    private Duration cpuAverageWindow = Duration.ofMinutes(10);
    private Duration restartsWindow = Duration.ofHours(1);
    private int missingDataReports = 3;

    public HealthThresholds thresholds() {
        return new HealthThresholds(
                offlineAfter, staleFactor, defaultInterval,
                serverErrorsPercent.toBand(), latencyP95Ms.toBand(),
                clientErrorsWarningPercent, clientErrorsMinRequestsPerSecond,
                hostCpuPercent.toBand(), memoryAvailablePercent.toBand(), diskFreePercent.toBand(),
                heapPercent.toBand(), poolPercent.toBand(), dbConnectionsPercent.toBand(),
                longestQueryMs.toBand(), backupMaxAge, outboxOldestSeconds.toBand(), restartsPerHour.toBand(),
                shortSustain, longSustain, circuitOpenFor, cpuAverageWindow, restartsWindow, missingDataReports);
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Band {

        private double warning;
        private double critical;

        HealthBand toBand() {
            return HealthBand.of(warning, critical);
        }
    }
}
