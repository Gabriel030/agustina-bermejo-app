package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.HealthReading;
import com.red_escuela.backend.platform.entity.PlatformInstanceSample;
import com.red_escuela.backend.shared.domain.Percentage;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

@Component
public class HealthReadingMapper {

    public HealthReading toReading(PlatformInstanceSample sample) {
        return HealthReading.builder()
                .sampledAt(sample.getSampledAt())
                .windowSeconds(sample.getWindowSeconds())
                .hostCpu(sample.getHostCpuPercent())
                .memoryAvailable(ratioOf(sample.getHostMemAvailableBytes(), sample.getHostMemTotalBytes()))
                .diskFree(ratioOf(sample.getHostDiskFreeBytes(), sample.getHostDiskTotalBytes()))
                .heapUsed(ratioOf(sample.getJvmHeapUsedBytes(), sample.getJvmHeapMaxBytes()))
                .poolUsed(ratioOf(sample.getPoolActive(), sample.getPoolMax()))
                .poolPending(sample.getPoolPending())
                .dbConnectionsUsed(ratioOf(sample.getDbConnections(), sample.getDbMaxConnections()))
                .serverErrors(ratioOf(sample.getRequests5xx(), sample.getRequestsTotal()))
                .clientErrors(ratioOf(sample.getRequests4xx(), sample.getRequestsTotal()))
                .requestsPerSecond(requestsPerSecondOf(sample))
                .p95Ms(sample.getLatencyP95Ms())
                .longestQueryMs(sample.getDbLongestQueryMs())
                .backupLastSuccessAt(sample.getBackupLastSuccessAt())
                .backupLastRunOk(sample.getBackupLastRunOk())
                .outboxOldestSeconds(sample.getOutboxOldestSeconds())
                .deadLetters(sample.getDeadLetters())
                .jobsStale(sample.getJobsStale())
                .jobsStaleCritical(sample.getJobsStaleCritical())
                .circuitsOpen(sample.getCircuitsOpen())
                .processUptimeSeconds(sample.getProcessUptimeSeconds())
                .build();
    }

    private static Percentage ratioOf(Number part, Number total) {
        if (part == null || total == null) {
            return null;
        }
        long boundedPart = Math.min(part.longValue(), total.longValue());
        return Percentage.ratio(Math.max(boundedPart, 0L), total.longValue()).orElse(null);
    }

    private static BigDecimal requestsPerSecondOf(PlatformInstanceSample sample) {
        Integer total = sample.getRequestsTotal();
        if (total == null || sample.getWindowSeconds() <= 0) {
            return null;
        }
        return BigDecimal.valueOf(total).divide(BigDecimal.valueOf(sample.getWindowSeconds()), 3, RoundingMode.HALF_UP);
    }
}
