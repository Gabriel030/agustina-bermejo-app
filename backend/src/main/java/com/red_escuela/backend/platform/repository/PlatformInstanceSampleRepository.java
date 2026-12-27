package com.red_escuela.backend.platform.repository;

import com.red_escuela.backend.platform.domain.InstanceMetricsReport;
import com.red_escuela.backend.platform.entity.PlatformInstanceSample;
import com.red_escuela.backend.shared.domain.Percentage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PlatformInstanceSampleRepository extends JpaRepository<PlatformInstanceSample, Long> {

    boolean existsByInstituteIdAndSampledAt(Long instituteId, LocalDateTime sampledAt);

    Optional<PlatformInstanceSample> findFirstByInstituteIdOrderBySampledAtDesc(Long instituteId);

    List<PlatformInstanceSample> findByInstituteIdAndSampledAtGreaterThanEqual(Long instituteId, LocalDateTime from);

    List<PlatformInstanceSample> findByInstituteIdAndSampledAtGreaterThanEqualOrderBySampledAtDesc(Long instituteId, LocalDateTime from);

    @Query("""
            select sample.sampledAt as sampledAt, sample.requestsTotal as requestsTotal, sample.requests4xx as requests4xx,
                   sample.requests5xx as requests5xx, sample.latencyP95Ms as latencyP95Ms, sample.hostCpuPercent as hostCpuPercent,
                   sample.hostMemTotalBytes as hostMemTotalBytes, sample.hostMemAvailableBytes as hostMemAvailableBytes,
                   sample.hostDiskTotalBytes as hostDiskTotalBytes, sample.hostDiskFreeBytes as hostDiskFreeBytes,
                   sample.jvmHeapUsedBytes as jvmHeapUsedBytes, sample.jvmHeapMaxBytes as jvmHeapMaxBytes,
                   sample.poolActive as poolActive, sample.dbSizeBytes as dbSizeBytes, sample.dbConnections as dbConnections
            from PlatformInstanceSample sample
            where sample.instituteId = :instituteId and sample.sampledAt >= :from and sample.sampledAt < :to
            """)
    List<MetricsSample> findMetricsBetween(
            @Param("instituteId") Long instituteId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("select sample.topRoutes as topRoutes from PlatformInstanceSample sample where sample.instituteId = :instituteId and sample.sampledAt >= :from and sample.sampledAt < :to")
    List<RoutesSample> findRoutesBetween(
            @Param("instituteId") Long instituteId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    interface MetricsSample {

        LocalDateTime getSampledAt();

        Integer getRequestsTotal();

        Integer getRequests4xx();

        Integer getRequests5xx();

        Integer getLatencyP95Ms();

        Percentage getHostCpuPercent();

        Long getHostMemTotalBytes();

        Long getHostMemAvailableBytes();

        Long getHostDiskTotalBytes();

        Long getHostDiskFreeBytes();

        Long getJvmHeapUsedBytes();

        Long getJvmHeapMaxBytes();

        Integer getPoolActive();

        Long getDbSizeBytes();

        Integer getDbConnections();
    }

    interface RoutesSample {

        List<InstanceMetricsReport.RouteTraffic> getTopRoutes();
    }

    @Query("select sample.instituteId as instituteId, max(sample.sampledAt) as sampledAt from PlatformInstanceSample sample where sample.instituteId in :instituteIds group by sample.instituteId")
    List<LatestSampleTime> findLatestSampleTimes(@Param("instituteIds") Collection<Long> instituteIds);

    interface LatestSampleTime {

        Long getInstituteId();

        LocalDateTime getSampledAt();
    }

    @Modifying
    @Query(value = """
            insert into platform_instance_sample_hourly (
                institute_id, hour_start, samples, requests_total, requests_4xx, requests_5xx,
                latency_p95_ms_max, host_cpu_percent_avg, host_mem_available_bytes_min,
                host_disk_free_bytes_min, pool_active_max)
            select institute_id, date_trunc('hour', sampled_at), count(*),
                   coalesce(sum(requests_total), 0), coalesce(sum(requests_4xx), 0), coalesce(sum(requests_5xx), 0),
                   max(latency_p95_ms), round(avg(host_cpu_percent), 2), min(host_mem_available_bytes),
                   min(host_disk_free_bytes), max(pool_active)
            from platform_instance_sample
            where sampled_at < :openHourStart
            group by institute_id, date_trunc('hour', sampled_at)
            on conflict (institute_id, hour_start) do nothing
            """, nativeQuery = true)
    int summarizeHoursBefore(@Param("openHourStart") LocalDateTime openHourStart);

    @Modifying
    @Query("delete from PlatformInstanceSample sample where sample.sampledAt < :cutoff")
    int deleteSampledBefore(@Param("cutoff") LocalDateTime cutoff);

    @Modifying
    @Query(value = "delete from platform_instance_sample_hourly where hour_start < :cutoff", nativeQuery = true)
    int deleteHourlyBefore(@Param("cutoff") LocalDateTime cutoff);
}
