package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.HostCapacity;
import com.red_escuela.backend.platform.domain.MetricSample;
import com.red_escuela.backend.platform.entity.PlatformInstanceSampleHourly;
import com.red_escuela.backend.platform.repository.PlatformInstanceSampleRepository.MetricsSample;
import com.red_escuela.backend.shared.domain.Percentage;
import org.springframework.stereotype.Component;

@Component
public class MetricSampleMapper {

    private static final int RAW_SAMPLE_WEIGHT = 1;

    public MetricSample fromRaw(MetricsSample raw) {
        return MetricSample.builder()
                .at(raw.getSampledAt())
                .weight(RAW_SAMPLE_WEIGHT)
                .requests(longOf(raw.getRequestsTotal()))
                .clientErrors(longOf(raw.getRequests4xx()))
                .serverErrors(longOf(raw.getRequests5xx()))
                .latencyP95Ms(raw.getLatencyP95Ms())
                .hostCpu(raw.getHostCpuPercent())
                .memoryUsed(usedOf(raw.getHostMemAvailableBytes(), raw.getHostMemTotalBytes()))
                .diskUsed(usedOf(raw.getHostDiskFreeBytes(), raw.getHostDiskTotalBytes()))
                .heapUsed(ratioOf(raw.getJvmHeapUsedBytes(), raw.getJvmHeapMaxBytes()))
                .poolActive(raw.getPoolActive())
                .dbSizeBytes(raw.getDbSizeBytes())
                .dbConnections(raw.getDbConnections())
                .build();
    }

    public MetricSample fromHourly(PlatformInstanceSampleHourly hourly, HostCapacity capacity) {
        return MetricSample.builder()
                .at(hourly.getHourStart())
                .weight(hourly.getSamples())
                .requests(hourly.getRequestsTotal())
                .clientErrors(hourly.getRequests4xx())
                .serverErrors(hourly.getRequests5xx())
                .latencyP95Ms(hourly.getLatencyP95MsMax())
                .hostCpu(hourly.getHostCpuPercentAvg())
                .memoryUsed(usedOf(hourly.getHostMemAvailableBytesMin(), capacity.memTotalBytes()))
                .diskUsed(usedOf(hourly.getHostDiskFreeBytesMin(), capacity.diskTotalBytes()))
                .poolActive(hourly.getPoolActiveMax())
                .build();
    }

    private static Long longOf(Integer value) {
        return value == null ? null : value.longValue();
    }

    private static Percentage usedOf(Long free, Long total) {
        if (free == null || total == null) {
            return null;
        }
        long boundedFree = Math.min(Math.max(free, 0L), total);
        return ratioOf(total - boundedFree, total);
    }

    private static Percentage ratioOf(Long part, Long total) {
        if (part == null || total == null) {
            return null;
        }
        long boundedPart = Math.min(Math.max(part, 0L), total);
        return Percentage.ratio(boundedPart, total).orElse(null);
    }
}
